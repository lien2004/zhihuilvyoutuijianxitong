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
 * 融合公式：score = 0.45*CB + 0.35*CF + 0.20*HOT（各路分数先归一化到 0-1）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendServiceImpl implements RecommendService {

    /** 行为权重：收藏(3) > 评分(0-5) > 浏览(1) */
    private static final double W_VIEW = 1.0;
    private static final double W_FAVORITE = 3.0;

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

        // 冷启动：没有任何行为数据，退化为热门推荐
        if (profile.isCold()) {
            List<RecommendItemVO> hotList = hotFallback(candidates, topK);
            saveRecords(userId, hotList);
            return hotList;
        }

        // ---- 三路打分 ----
        Map<Integer, Double> cfScores = itemCfScores(profile, candidates);
        Map<Integer, Double> cbScores = new HashMap<>();
        Map<Integer, Double> popScores = new HashMap<>();
        for (Attraction a : candidates) {
            cbScores.put(a.getAttractionId(), cbScore(profile, a));
            popScores.put(a.getAttractionId(), popularityScore(a, candidates));
        }

        // ---- 各路归一化后加权融合 ----
        Map<Integer, Double> cbNorm = normalize(cbScores);
        Map<Integer, Double> cfNorm = normalize(cfScores);
        Map<Integer, Double> popNorm = normalize(popScores);

        // 已收藏的不再推荐
        Set<Integer> favorited = favoriteService.list(new LambdaQueryWrapper<com.travel.entity.UserFavorite>()
                        .eq(com.travel.entity.UserFavorite::getUserId, userId)
                        .eq(com.travel.entity.UserFavorite::getItemType, "attraction"))
                .stream().map(com.travel.entity.UserFavorite::getItemId).collect(Collectors.toSet());

        List<RecommendItemVO> results = new ArrayList<>();
        for (Attraction a : candidates) {
            Integer id = a.getAttractionId();
            if (favorited.contains(id)) {
                continue;
            }
            double score = 100 * (0.45 * cbNorm.getOrDefault(id, 0.0)
                    + 0.35 * cfNorm.getOrDefault(id, 0.0)
                    + 0.20 * popNorm.getOrDefault(id, 0.0));

            RecommendItemVO vo = toVO(a, null);
            vo.setScore(Math.round(score * 10) / 10.0);
            vo.setAlgorithm("Hybrid");
            vo.setReason(buildReason(profile, a, cbNorm.getOrDefault(id, 0.0), cfNorm.getOrDefault(id, 0.0)));
            results.add(vo);
        }
        results.sort(Comparator.comparing(RecommendItemVO::getScore).reversed());
        List<RecommendItemVO> top = results.subList(0, Math.min(topK, results.size()));
        saveRecords(userId, top);
        return top;
    }

    @Override
    public List<RecommendItemVO> similarAttractions(Integer attractionId, int topK) {
        Attraction base = attractionService.getById(attractionId);
        if (base == null) {
            return List.of();
        }
        Set<String> baseTags = parseTags(base.getTags());
        List<RecommendItemVO> result = new ArrayList<>();
        for (Attraction a : attractionService.list(new LambdaQueryWrapper<Attraction>()
                .eq(Attraction::getStatus, 1).ne(Attraction::getAttractionId, attractionId))) {
            // 相似度 = 0.45同分类 + 0.25同目的地 + 0.20标签重合(Jaccard) + 0.10质量
            double sameCat = base.getCategoryId() != null && base.getCategoryId().equals(a.getCategoryId()) ? 1 : 0;
            double sameDest = base.getDestinationId() != null && base.getDestinationId().equals(a.getDestinationId()) ? 1 : 0;
            Set<String> tags = parseTags(a.getTags());
            double jaccard = jaccard(baseTags, tags);
            double score = 0.45 * sameCat + 0.25 * sameDest + 0.20 * jaccard + 0.10 *
                    (a.getRating() == null ? 0 : a.getRating().doubleValue() / 5);

            RecommendItemVO vo = toVO(a, null);
            vo.setScore(Math.round(score * 100 * 10) / 10.0);
            vo.setAlgorithm("CB");
            String reason = sameCat == 1 ? "与当前景点同属「" + categoryName(a.getCategoryId()) + "」"
                    : sameDest == 1 ? "同在「" + destinationName(a.getDestinationId()) + "」的热门景点"
                    : jaccard > 0 ? "标签高度相似：" + String.join(" / ", tags) : "高分相似景点";
            vo.setReason(reason);
            result.add(vo);
        }
        result.sort(Comparator.comparing(RecommendItemVO::getScore).reversed());
        return result.subList(0, Math.min(topK, result.size()));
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

        // 隐式行为：浏览/收藏
        Map<Integer, Double> itemScores = profile.getItemScores();
        List<UserBehavior> behaviors = behaviorMapper.selectList(
                new LambdaQueryWrapper<UserBehavior>()
                        .eq(UserBehavior::getUserId, userId)
                        .eq(UserBehavior::getItemType, "attraction"));
        for (UserBehavior b : behaviors) {
            double w = "favorite".equals(b.getActionType()) ? W_FAVORITE : W_VIEW;
            itemScores.merge(b.getItemId(), w, Math::max);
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

    private double cbScore(UserProfile profile, Attraction a) {
        // 分类偏好（归一化到 0-1）
        double maxAffinity = profile.getCategoryAffinity().values().stream()
                .mapToDouble(Double::doubleValue).max().orElse(1);
        double catScore = profile.getCategoryAffinity().getOrDefault(a.getCategoryId(), 0.0) / maxAffinity;
        // 显式偏好类型名直接命中加成
        if (StrUtil.isNotBlank(profile.getPreferredTypeNames())
                && profile.getPreferredTypeNames().contains(StrUtil.nullToEmpty(categoryName(a.getCategoryId())))) {
            catScore = Math.max(catScore, 0.8);
        }

        double maxDest = profile.getDestinationAffinity().values().stream()
                .mapToDouble(Double::doubleValue).max().orElse(1);
        double destScore = profile.getDestinationAffinity().getOrDefault(a.getDestinationId(), 0.0) / maxDest;

        // 价格匹配：与用户交互过的平均票价越接近得分越高
        double priceScore = 0.5;
        if (profile.getAvgPrice() != null && a.getTicketPrice() != null) {
            double diff = Math.abs(a.getTicketPrice().doubleValue() - profile.getAvgPrice());
            priceScore = 1 - Math.min(diff / Math.max(profile.getAvgPrice(), 100), 1);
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
            double w = "favorite".equals(b.getActionType()) ? W_FAVORITE : W_VIEW;
            itemVectors.computeIfAbsent(b.getItemId(), k -> new HashMap<>())
                    .merge(b.getUserId(), w, Math::max);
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

    /** 热度兜底：浏览量归一化 + 评分加权 */
    private List<RecommendItemVO> hotFallback(List<Attraction> candidates, int topK) {
        List<RecommendItemVO> list = new ArrayList<>();
        for (Attraction a : candidates) {
            RecommendItemVO vo = toVO(a, null);
            double score = popularityScore(a, candidates) * 60
                    + (a.getRating() == null ? 0 : a.getRating().doubleValue()) * 8;
            vo.setScore(Math.round(score * 10) / 10.0);
            vo.setAlgorithm("HOT");
            vo.setReason("全网热度TOP，" + a.getViewCount() + " 人浏览过");
            list.add(vo);
        }
        list.sort(Comparator.comparing(RecommendItemVO::getScore).reversed());
        return list.subList(0, Math.min(topK, list.size()));
    }

    private double popularityScore(Attraction a, List<Attraction> all) {
        int max = all.stream().mapToInt(x -> x.getViewCount() == null ? 0 : x.getViewCount()).max().orElse(1);
        int v = a.getViewCount() == null ? 0 : a.getViewCount();
        return max == 0 ? 0 : (double) v / max;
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
    private String buildReason(UserProfile profile, Attraction a, double cbNorm, double cfNorm) {
        String catName = categoryName(a.getCategoryId());
        List<String> parts = new ArrayList<>();
        if (StrUtil.isNotBlank(profile.getPreferredTypeNames()) && profile.getPreferredTypeNames().contains(StrUtil.nullToEmpty(catName))) {
            parts.add("符合你偏好的「" + catName + "」");
        } else if (cbNorm > 0.5) {
            parts.add("与你浏览/收藏过的景点口味相似");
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

    private RecommendItemVO toVO(Attraction a, Integer recommendationId) {
        RecommendItemVO vo = new RecommendItemVO();
        vo.setRecommendationId(recommendationId);
        vo.setAttractionId(a.getAttractionId());
        vo.setName(a.getName());
        vo.setDestinationName(destinationName(a.getDestinationId()));
        vo.setCategoryName(categoryName(a.getCategoryId()));
        vo.setTicketPrice(a.getTicketPrice());
        vo.setRating(a.getRating());
        vo.setImageUrl(a.getImageUrl());
        vo.setViewCount(a.getViewCount());
        return vo;
    }

    private String categoryName(Integer id) {
        if (id == null) return "综合";
        Category c = categoryService.getById(id);
        return c == null ? "综合" : c.getName();
    }

    private String destinationName(Integer id) {
        if (id == null) return "未知";
        Destination d = destinationService.getById(id);
        return d == null ? "未知" : d.getName();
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
