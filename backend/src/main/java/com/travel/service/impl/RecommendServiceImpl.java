package com.travel.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.travel.entity.Attraction;
import com.travel.entity.Category;
import com.travel.entity.Destination;
import com.travel.entity.Recommendation;
import com.travel.entity.Review;
import com.travel.entity.UserBehavior;
import com.travel.entity.UserPreference;
import com.travel.mapper.UserBehaviorMapper;
import com.travel.mapper.UserPreferenceMapper;
import com.travel.recommend.UserProfile;
import com.travel.service.AttractionService;
import com.travel.service.CategoryService;
import com.travel.service.DestinationService;
import com.travel.service.RecommendService;
import com.travel.service.ReviewService;
import com.travel.service.UserFavoriteService;
import com.travel.vo.RecommendItemVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 推荐引擎实现（纯 Java，无第三方算法库，便于理解与答辩讲解）
 *
 * 思路：三路打分 -> 归一化 -> 加权融合
 *   1. CB  基于内容：用户画像(分类/目的地/价格/质量偏好) 与景点特征匹配
 *   2. CF  基于物品的协同过滤：行为共现矩阵 + 余弦相似度（"喜欢A的人也喜欢B"）
 *   3. HOT 热度兜底：解决冷启动与数据稀疏
 * 融合公式（各路分数先归一化到 0-1）：
 *   HOT 固定 0.20 兜底；CB 与 CF 动态分配剩余 0.80：
 *   wCF = 0.35 * min(1, 行为量/10)，wCB = 0.80 - wCF
 *   —— 行为少时以内容匹配为主，行为积累后协同过滤权重逐步提高
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendServiceImpl implements RecommendService {

    /** 行为权重：收藏(3) > 想去(2) > 浏览(1)；评分为 0-5 单独计权 */
    private static final double W_VIEW = 1.0;
    private static final double W_WANT = 2.0;
    private static final double W_FAVORITE = 3.0;

    /** 时间衰减半衰期（天）：14 天前的行为权重衰减一半 */
    private static final double HALF_LIFE_DAYS = 14.0;

    private final AttractionService attractionService;
    private final CategoryService categoryService;
    private final DestinationService destinationService;
    private final UserBehaviorMapper behaviorMapper;
    private final UserPreferenceMapper preferenceMapper;
    private final ReviewService reviewService;
    private final UserFavoriteService favoriteService;
    private final com.travel.service.RecommendationService recommendationService;

    // ==================== 主流程 ====================

    @Override
    public List<RecommendItemVO> recommendForUser(Integer userId, int topK) {
        List<Attraction> candidates = attractionService.list(
                new LambdaQueryWrapper<Attraction>().eq(Attraction::getStatus, 1));
        UserProfile profile = buildProfile(userId);
        // 分类/目的地名称映射一次性加载，避免逐条 getById 造成 N+1 查询（景点量大时全表 VO 组装会拖垮接口）
        Map<Integer, String> catNames = loadCategoryNames();
        Map<Integer, String> destNames = loadDestinationNames();

        // 冷启动：没有任何行为数据，退化为热门推荐
        if (profile.isCold()) {
            List<RecommendItemVO> hotList = hotFallback(candidates, topK, catNames, destNames);
            saveRecords(userId, hotList);
            return hotList;
        }

        // ---- 三路打分 ----
        Map<Integer, Double> cfScores = itemCfScores(profile, candidates);
        Map<Integer, Double> cbScores = new HashMap<>();
        Map<Integer, Double> popScores = new HashMap<>();
        int maxViews = candidates.stream()
                .mapToInt(x -> x.getViewCount() == null ? 0 : x.getViewCount()).max().orElse(1);
        for (Attraction a : candidates) {
            cbScores.put(a.getAttractionId(), cbScore(profile, a, catNames));
            popScores.put(a.getAttractionId(), popularity(a, maxViews));
        }

        // ---- 各路归一化后加权融合（权重随行为量动态调整） ----
        Map<Integer, Double> cbNorm = normalize(cbScores);
        Map<Integer, Double> cfNorm = normalize(cfScores);
        Map<Integer, Double> popNorm = normalize(popScores);
        // 行为量 0 -> 纯内容推荐（新用户偏好初值）；行为量 >=10 -> CB/CF 达到稳态配比
        double wCf = 0.35 * Math.min(1.0, profile.getInteractionCount() / 10.0);
        double wCb = 0.80 - wCf;
        double wHot = 0.20;

        // 已收藏的不再推荐
        Set<Integer> favorited = favoriteService.list(new LambdaQueryWrapper<com.travel.entity.UserFavorite>()
                        .eq(com.travel.entity.UserFavorite::getUserId, userId)
                        .eq(com.travel.entity.UserFavorite::getItemType, "attraction"))
                .stream().map(com.travel.entity.UserFavorite::getItemId).collect(Collectors.toSet());

        // 先按融合分排序取 Top-K，再组装 VO（避免对全体候选逐一构建 VO/推荐理由）
        List<Attraction> ranked = candidates.stream()
                .filter(a -> !favorited.contains(a.getAttractionId()))
                .sorted(Comparator.comparingDouble((Attraction a) -> fusedScore(a.getAttractionId(), cbNorm, cfNorm, popNorm, wCb, wCf, wHot)).reversed())
                .limit(topK)
                .toList();

        List<RecommendItemVO> top = new ArrayList<>();
        for (Attraction a : ranked) {
            Integer id = a.getAttractionId();
            RecommendItemVO vo = toVO(a, null, catNames, destNames);
            vo.setScore(Math.round(fusedScore(id, cbNorm, cfNorm, popNorm, wCb, wCf, wHot) * 100 * 10) / 10.0);
            vo.setAlgorithm("Hybrid");
            vo.setReason(buildReason(profile, a, cbNorm.getOrDefault(id, 0.0), cfNorm.getOrDefault(id, 0.0), catNames));
            top.add(vo);
        }
        saveRecords(userId, top);
        return top;
    }

    @Override
    public List<RecommendItemVO> similarAttractions(Integer attractionId, int topK) {
        Attraction base = attractionService.getById(attractionId);
        if (base == null) {
            return List.of();
        }
        Map<Integer, String> catNames = loadCategoryNames();
        Map<Integer, String> destNames = loadDestinationNames();
        Set<String> baseTags = parseTags(base.getTags());
        List<Attraction> all = attractionService.list(new LambdaQueryWrapper<Attraction>()
                .eq(Attraction::getStatus, 1).ne(Attraction::getAttractionId, attractionId));
        // 先按相似度排序取 Top-K，再组装 VO（全量景点时逐个组装 VO/理由会产生 N+1 查询）
        List<Attraction> ranked = all.stream()
                .sorted(Comparator.comparingDouble((Attraction a) -> simScore(base, a, baseTags)).reversed())
                .limit(topK)
                .toList();

        List<RecommendItemVO> result = new ArrayList<>();
        for (Attraction a : ranked) {
            // 相似度 = 0.45同分类 + 0.25同目的地 + 0.20标签重合(Jaccard) + 0.10质量
            boolean sameCat = base.getCategoryId() != null && base.getCategoryId().equals(a.getCategoryId());
            boolean sameDest = base.getDestinationId() != null && base.getDestinationId().equals(a.getDestinationId());
            Set<String> tags = parseTags(a.getTags());
            double jaccard = jaccard(baseTags, tags);

            RecommendItemVO vo = toVO(a, null, catNames, destNames);
            vo.setScore(Math.round(simScore(base, a, baseTags) * 100 * 10) / 10.0);
            vo.setAlgorithm("CB");
            String reason = sameCat ? "与当前景点同属「" + catNames.getOrDefault(a.getCategoryId(), "综合") + "」"
                    : sameDest ? "同在「" + destNames.getOrDefault(a.getDestinationId(), "未知") + "」的热门景点"
                    : jaccard > 0 ? "标签高度相似：" + String.join(" / ", tags) : "高分相似景点";
            vo.setReason(reason);
            result.add(vo);
        }
        return result;
    }

    /** 相似度打分：0.45同分类 + 0.25同目的地 + 0.20标签重合(Jaccard) + 0.10质量 */
    private double simScore(Attraction base, Attraction a, Set<String> baseTags) {
        double sameCat = base.getCategoryId() != null && base.getCategoryId().equals(a.getCategoryId()) ? 1 : 0;
        double sameDest = base.getDestinationId() != null && base.getDestinationId().equals(a.getDestinationId()) ? 1 : 0;
        double jaccard = jaccard(baseTags, parseTags(a.getTags()));
        return 0.45 * sameCat + 0.25 * sameDest + 0.20 * jaccard + 0.10 *
                (a.getRating() == null ? 0 : a.getRating().doubleValue() / 5);
    }

    @Override
    public void markClicked(Integer userId, Integer recommendationId) {
        recommendationService.update(new LambdaUpdateWrapper<Recommendation>()
                .eq(Recommendation::getRecommendationId, recommendationId)
                .eq(Recommendation::getUserId, userId)
                .set(Recommendation::getIsClicked, 1));
    }

    // ==================== 用户画像 ====================

    /**
     * 显式偏好(user_preference) + 隐式行为(user_behavior + review) 融合成画像
     */
    private UserProfile buildProfile(Integer userId) {
        UserProfile profile = new UserProfile();
        profile.setUserId(userId);

        // 显式偏好
        UserPreference pref = preferenceMapper.selectOne(
                new LambdaQueryWrapper<UserPreference>().eq(UserPreference::getUserId, userId));
        if (pref != null) {
            profile.setBudgetLevel(pref.getBudgetLevel() == null ? 2 : pref.getBudgetLevel());
            profile.setPreferredTypeNames(pref.getPreferredType());
        }

        // 隐式行为：浏览(1)/想去(2)/收藏(3)，并按时间指数衰减（半衰期14天）——近期行为更能代表当前兴趣
        Map<Integer, Double> itemScores = profile.getItemScores();
        List<UserBehavior> behaviors = behaviorMapper.selectList(
                new LambdaQueryWrapper<UserBehavior>()
                        .eq(UserBehavior::getUserId, userId)
                        .eq(UserBehavior::getItemType, "attraction"));
        for (UserBehavior b : behaviors) {
            itemScores.merge(b.getItemId(), behaviorWeight(b), Math::max);
        }
        // 评分行为：分数即权重（0-5）
        for (Review r : reviewService.list(new LambdaQueryWrapper<Review>()
                .eq(Review::getUserId, userId).eq(Review::getItemType, "attraction"))) {
            itemScores.merge(r.getItemId(), r.getRating() == null ? 0 : r.getRating().doubleValue(), Math::max);
        }

        profile.setInteractionCount(itemScores.size());
        if (profile.isCold()) {
            return profile;
        }

        // 按交互过的景点累加分类/目的地偏好，并计算平均票价
        Map<Attraction, Double> interacted = attractionService.listByIds(itemScores.keySet()).stream()
                .collect(Collectors.toMap(a -> a, a -> itemScores.get(a.getAttractionId())));
        double priceSum = 0, weightSum = 0;
        for (Map.Entry<Attraction, Double> e : interacted.entrySet()) {
            Attraction a = e.getKey();
            double w = e.getValue();
            if (a.getCategoryId() != null) {
                profile.getCategoryAffinity().merge(a.getCategoryId(), w, Double::sum);
            }
            if (a.getDestinationId() != null) {
                profile.getDestinationAffinity().merge(a.getDestinationId(), w, Double::sum);
            }
            if (a.getTicketPrice() != null) {
                priceSum += a.getTicketPrice().doubleValue() * w;
                weightSum += w;
            }
        }
        profile.setAvgPrice(weightSum > 0 ? priceSum / weightSum : null);
        return profile;
    }

    // ==================== CB：基于内容打分 ====================

    private double cbScore(UserProfile profile, Attraction a, Map<Integer, String> catNames) {
        // 分类偏好（归一化到 0-1）
        double maxAffinity = profile.getCategoryAffinity().values().stream()
                .mapToDouble(Double::doubleValue).max().orElse(1);
        double catScore = profile.getCategoryAffinity().getOrDefault(a.getCategoryId(), 0.0) / maxAffinity;
        // 显式偏好类型名直接命中加成
        if (StrUtil.isNotBlank(profile.getPreferredTypeNames())
                && profile.getPreferredTypeNames().contains(catNames.getOrDefault(a.getCategoryId(), ""))) {
            catScore = Math.max(catScore, 0.8);
        }

        double maxDest = profile.getDestinationAffinity().values().stream()
                .mapToDouble(Double::doubleValue).max().orElse(1);
        double destScore = profile.getDestinationAffinity().getOrDefault(a.getDestinationId(), 0.0) / maxDest;

        // 价格匹配：优先用交互过的平均票价；无行为时退化为消费水平对应的档位票价
        double priceScore = 0.5;
        double targetPrice = profile.getAvgPrice() != null ? profile.getAvgPrice()
                : budgetTargetPrice(profile.getBudgetLevel());
        if (targetPrice > 0 && a.getTicketPrice() != null) {
            double diff = Math.abs(a.getTicketPrice().doubleValue() - targetPrice);
            priceScore = 1 - Math.min(diff / Math.max(targetPrice, 100), 1);
        }

        double quality = a.getRating() == null ? 0 : a.getRating().doubleValue() / 5;
        return 0.35 * catScore + 0.20 * destScore + 0.15 * priceScore + 0.30 * quality;
    }

    // ==================== CF：基于物品的协同过滤 ====================

    /**
     * Item-Based CF：
     *  1) 用全体用户的行为构建 物品-用户 加权矩阵
     *  2) 计算候选景点与用户交互过景点之间的余弦相似度
     *  3) 加权汇总得到候选景点的 CF 预测分
     */
    private Map<Integer, Double> itemCfScores(UserProfile profile, List<Attraction> candidates) {
        // 全体用户对景点的行为矩阵：itemId -> (userId -> score)
        List<UserBehavior> all = behaviorMapper.selectList(
                new LambdaQueryWrapper<UserBehavior>().eq(UserBehavior::getItemType, "attraction"));
        Map<Integer, Map<Integer, Double>> itemVectors = new HashMap<>();
        for (UserBehavior b : all) {
            itemVectors.computeIfAbsent(b.getItemId(), k -> new HashMap<>())
                    .merge(b.getUserId(), behaviorWeight(b), Math::max);
        }
        for (Review r : reviewService.list(new LambdaQueryWrapper<Review>()
                .eq(Review::getItemType, "attraction"))) {
            itemVectors.computeIfAbsent(r.getItemId(), k -> new HashMap<>())
                    .merge(r.getUserId(), r.getRating() == null ? 0 : r.getRating().doubleValue(), Math::max);
        }

        Map<Integer, Double> result = new HashMap<>();
        for (Attraction candidate : candidates) {
            Map<Integer, Double> vecJ = itemVectors.get(candidate.getAttractionId());
            if (vecJ == null || vecJ.isEmpty()) {
                continue; // 无任何交互数据的景点 CF 分为 0，由 CB/热度兜底
            }
            double dot = 0, simSum = 0;
            for (Map.Entry<Integer, Double> e : profile.getItemScores().entrySet()) {
                Map<Integer, Double> vecI = itemVectors.get(e.getKey());
                if (vecI == null) {
                    continue;
                }
                double sim = cosine(vecI, vecJ);
                if (sim > 0) {
                    dot += e.getValue() * sim;
                    simSum += sim;
                }
            }
            if (simSum > 0) {
                result.put(candidate.getAttractionId(), dot / simSum);
            }
        }
        return result;
    }

    /** 余弦相似度 cos(θ) = A·B / (|A|×|B|)，两个向量的并集维度上计算 */
    private double cosine(Map<Integer, Double> a, Map<Integer, Double> b) {
        Set<Integer> dims = new HashSet<>(a.keySet());
        dims.addAll(b.keySet());
        double dot = 0, normA = 0, normB = 0;
        for (Integer dim : dims) {
            double x = a.getOrDefault(dim, 0.0);
            double y = b.getOrDefault(dim, 0.0);
            dot += x * y;
            normA += x * x;
            normB += y * y;
        }
        double denom = Math.sqrt(normA) * Math.sqrt(normB);
        return denom == 0 ? 0 : dot / denom;
    }

    // ==================== 工具方法 ====================

    /**
     * 单条行为权重 = 行为类型权重 × 时间衰减因子。
     * 时间衰减：w * 0.5^(间隔天数/14)，14 天前的行为权重减半，抑制过时兴趣、跟踪偏好漂移。
     */
    private double behaviorWeight(UserBehavior b) {
        double w = switch (StrUtil.nullToEmpty(b.getActionType())) {
            case "favorite" -> W_FAVORITE;
            case "want" -> W_WANT;
            default -> W_VIEW; // view 及其他轻行为
        };
        if (b.getCreateTime() == null) {
            return w;
        }
        long daysAgo = java.time.Duration.between(b.getCreateTime(),
                java.time.LocalDateTime.now()).toDays();
        if (daysAgo <= 0) {
            return w;
        }
        return w * Math.pow(0.5, daysAgo / HALF_LIFE_DAYS);
    }

    /** 消费水平映射的目标票价档位：1经济约50元 / 2适中约120元 / 3品质约250元 */
    private double budgetTargetPrice(Integer budgetLevel) {
        if (budgetLevel == null) {
            return 0;
        }
        return switch (budgetLevel) {
            case 1 -> 50;
            case 3 -> 250;
            default -> 120;
        };
    }

    /** 热度兑底：浏览量归一化 + 评分加权（先排序取 Top-K 再组装 VO，避免全量 N+1） */
    private List<RecommendItemVO> hotFallback(List<Attraction> candidates, int topK,
                                              Map<Integer, String> catNames, Map<Integer, String> destNames) {
        int maxViews = candidates.stream()
                .mapToInt(x -> x.getViewCount() == null ? 0 : x.getViewCount()).max().orElse(1);
        List<Attraction> ranked = candidates.stream()
                .sorted(Comparator.comparingDouble((Attraction a) -> popularity(a, maxViews) * 60
                        + (a.getRating() == null ? 0 : a.getRating().doubleValue()) * 8).reversed())
                .limit(topK)
                .toList();
        List<RecommendItemVO> list = new ArrayList<>();
        for (Attraction a : ranked) {
            RecommendItemVO vo = toVO(a, null, catNames, destNames);
            double score = popularity(a, maxViews) * 60
                    + (a.getRating() == null ? 0 : a.getRating().doubleValue()) * 8;
            vo.setScore(Math.round(score * 10) / 10.0);
            vo.setAlgorithm("HOT");
            vo.setReason("全网热度TOP，" + a.getViewCount() + " 人浏览过");
            list.add(vo);
        }
        return list;
    }
    
    /** 热度归一化（maxViews 由调用方预计算，避免循环内重复求最值） */
    private double popularity(Attraction a, int maxViews) {
        int v = a.getViewCount() == null ? 0 : a.getViewCount();
        return maxViews == 0 ? 0 : (double) v / maxViews;
    }
    
    /** 三路归一化分数动态加权融合（0-1）：wCF 随行为量增长，wCB 相应回落 */
    private double fusedScore(Integer id, Map<Integer, Double> cbNorm, Map<Integer, Double> cfNorm,
                              Map<Integer, Double> popNorm, double wCb, double wCf, double wHot) {
        return wCb * cbNorm.getOrDefault(id, 0.0)
                + wCf * cfNorm.getOrDefault(id, 0.0)
                + wHot * popNorm.getOrDefault(id, 0.0);
    }

    /** 把一组分数线性归一化到 0-1（各路分数尺度不同，必须归一化后再融合） */
    private Map<Integer, Double> normalize(Map<Integer, Double> scores) {
        if (scores.isEmpty()) {
            return scores;
        }
        double max = scores.values().stream().mapToDouble(Double::doubleValue).max().orElse(1);
        if (max <= 0) {
            return scores;
        }
        Map<Integer, Double> result = new HashMap<>();
        scores.forEach((k, v) -> result.put(k, v / max));
        return result;
    }

    /** 生成可解释的推荐理由：哪个因子主导就解释哪个 */
    private String buildReason(UserProfile profile, Attraction a, double cbNorm, double cfNorm,
                               Map<Integer, String> catNames) {
        String catName = catNames.getOrDefault(a.getCategoryId(), "综合");
        List<String> parts = new ArrayList<>();
        if (StrUtil.isNotBlank(profile.getPreferredTypeNames()) && profile.getPreferredTypeNames().contains(StrUtil.nullToEmpty(catName))) {
            parts.add("符合你选择的「" + catName + "」偏好");
        } else if (cbNorm > 0.5) {
            // 无行为新用户走偏好初值打分，不能说"浏览/收藏过"
            parts.add(profile.getInteractionCount() == 0
                    ? "与你的旅游偏好设置匹配"
                    : "与你浏览/收藏过的景点口味相似");
        }
        if (cfNorm > 0.3) {
            parts.add("与你兴趣相近的旅行者也喜欢");
        }
        if (a.getRating() != null && a.getRating().compareTo(new BigDecimal("4.8")) >= 0) {
            parts.add("高分好评 " + a.getRating() + " 分");
        }
        if (parts.isEmpty()) {
            parts.add("根据你的偏好综合推荐");
        }
        return String.join("，", parts);
    }

    /** 推荐结果落库：清掉该用户旧的未点击记录，写入本次 Top-K 快照（点击历史保留，供统计） */
    private void saveRecords(Integer userId, List<RecommendItemVO> items) {
        if (userId == null) {
            return;
        }
        recommendationService.remove(new LambdaQueryWrapper<Recommendation>()
                .eq(Recommendation::getUserId, userId)
                .eq(Recommendation::getItemType, "attraction")
                .eq(Recommendation::getIsClicked, 0));
        for (RecommendItemVO vo : items) {
            Recommendation record = new Recommendation();
            record.setUserId(userId);
            record.setItemType("attraction");
            record.setItemId(vo.getAttractionId());
            record.setScore(BigDecimal.valueOf(vo.getScore()));
            record.setReason(vo.getReason());
            record.setAlgorithm(vo.getAlgorithm());
            record.setIsClicked(0);
            recommendationService.save(record);
            vo.setRecommendationId(record.getRecommendationId());
        }
    }

    private RecommendItemVO toVO(Attraction a, Integer recommendationId,
                                 Map<Integer, String> catNames, Map<Integer, String> destNames) {
        RecommendItemVO vo = new RecommendItemVO();
        vo.setRecommendationId(recommendationId);
        vo.setAttractionId(a.getAttractionId());
        vo.setName(a.getName());
        vo.setDestinationName(destNames.getOrDefault(a.getDestinationId(), "未知"));
        vo.setCategoryName(catNames.getOrDefault(a.getCategoryId(), "综合"));
        vo.setTicketPrice(a.getTicketPrice());
        vo.setRating(a.getRating());
        vo.setImageUrl(a.getImageUrl());
        vo.setViewCount(a.getViewCount());
        return vo;
    }

    /** 分类名称映射一次性加载（分类表极小，全量查询远快于逐条 getById） */
    private Map<Integer, String> loadCategoryNames() {
        return categoryService.list().stream()
                .collect(Collectors.toMap(Category::getCategoryId, Category::getName, (x, y) -> x));
    }

    /** 目的地名称映射一次性加载（避免对每个候选景点单独查询） */
    private Map<Integer, String> loadDestinationNames() {
        return destinationService.list().stream()
                .collect(Collectors.toMap(Destination::getDestinationId, Destination::getName, (x, y) -> x));
    }

    private Set<String> parseTags(String json) {
        try {
            return StrUtil.isBlank(json) ? Set.of() : new HashSet<>(JSONUtil.parseArray(json).toList(String.class));
        } catch (Exception e) {
            return Set.of();
        }
    }

    /** Jaccard 相似度 = 交集 / 并集 */
    private double jaccard(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0;
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        Set<String> inter = new HashSet<>(a);
        inter.retainAll(b);
        return (double) inter.size() / union.size();
    }
}
