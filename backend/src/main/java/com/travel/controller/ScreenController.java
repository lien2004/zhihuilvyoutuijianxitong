package com.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.travel.common.Result;
import com.travel.entity.Attraction;
import com.travel.entity.Category;
import com.travel.entity.Destination;
import com.travel.entity.UserBehavior;
import com.travel.entity.UserFavorite;
import com.travel.entity.UserPreference;
import com.travel.service.AttractionService;
import com.travel.service.CategoryService;
import com.travel.service.DestinationService;
import com.travel.service.UserBehaviorService;
import com.travel.service.UserFavoriteService;
import com.travel.service.UserPreferenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 数据大屏聚合接口（免登录，供 /screen 全屏可视化页面使用）
 * 数据主要来自爬虫采集的全国 5A 景区名录（crawler/crawl_attractions.py）
 */
@RestController
@RequestMapping("/api/screen")
@RequiredArgsConstructor
public class ScreenController {

    private final AttractionService attractionService;
    private final DestinationService destinationService;
    private final CategoryService categoryService;
    private final UserBehaviorService userBehaviorService;
    private final UserPreferenceService userPreferenceService;
    private final UserFavoriteService userFavoriteService;

    /** 省份名称标准化：去掉 省/市/自治区 等后缀，与地图 GeoJSON 匹配用短名 */
    private static final Map<String, String> PROVINCE_ALIAS = buildAlias();

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        List<Attraction> attractions = attractionService.list(new LambdaQueryWrapper<Attraction>()
                .eq(Attraction::getStatus, 1));
        Map<Integer, Destination> destMap = destinationService.list().stream()
                .collect(Collectors.toMap(Destination::getDestinationId, d -> d, (a, b) -> a));

        // ==================== 按省份聚合（地图着色 + 悬浮详情） ====================
        Map<String, List<Attraction>> byProvince = new LinkedHashMap<>();
        for (Attraction a : attractions) {
            Destination d = a.getDestinationId() == null ? null : destMap.get(a.getDestinationId());
            if (d == null || d.getProvince() == null) {
                continue;
            }
            String province = PROVINCE_ALIAS.getOrDefault(d.getProvince().trim(), d.getProvince().trim());
            byProvince.computeIfAbsent(province, k -> new ArrayList<>()).add(a);
        }
        // 各省覆盖的目的地（城市）数量
        Map<String, Long> realCityCount = new LinkedHashMap<>();
        for (Destination d : destMap.values()) {
            if (d.getProvince() == null) continue;
            String province = PROVINCE_ALIAS.getOrDefault(d.getProvince().trim(), d.getProvince().trim());
            realCityCount.merge(province, 1L, Long::sum);
        }

        List<Map<String, Object>> provinces = new ArrayList<>();
        for (Map.Entry<String, List<Attraction>> e : byProvince.entrySet()) {
            List<Attraction> list = e.getValue().stream()
                    .sorted(Comparator.comparing(Attraction::getViewCount,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .toList();
            long totalViews = list.stream()
                    .mapToLong(a -> a.getViewCount() == null ? 0 : a.getViewCount())
                    .sum();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("province", e.getKey());
            item.put("attractionCount", list.size());
            item.put("cityCount", realCityCount.getOrDefault(e.getKey(), 0L));
            item.put("totalViews", totalViews);
            item.put("topAttractions", list.stream().limit(3).map(Attraction::getName).toList());
            provinces.add(item);
        }
        provinces.sort(Comparator.comparing((Map<String, Object> p) -> ((Number) p.get("attractionCount")).longValue())
                .reversed());

        // ==================== 人气榜 & 地图涟漪点（有坐标且有浏览热度的景点） ====================
        List<Map<String, Object>> topViews = attractions.stream()
                .filter(a -> a.getViewCount() != null && a.getViewCount() > 0
                        && a.getLongitude() != null && a.getLatitude() != null)
                .sorted(Comparator.comparing(Attraction::getViewCount, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(20)
                .map(a -> {
                    Map<String, Object> m = new LinkedHashMap<String, Object>();
                    m.put("name", a.getName());
                    m.put("viewCount", a.getViewCount());
                    m.put("lng", a.getLongitude());
                    m.put("lat", a.getLatitude());
                    m.put("rating", a.getRating());
                    Destination d = a.getDestinationId() == null ? null : destMap.get(a.getDestinationId());
                    m.put("province", d == null || d.getProvince() == null ? ""
                            : PROVINCE_ALIAS.getOrDefault(d.getProvince(), d.getProvince()));
                    return m;
                }).collect(Collectors.toList());

        // ==================== 城市排行 TOP10 ====================
        Map<Integer, Long> byDest = attractions.stream()
                .filter(a -> a.getDestinationId() != null)
                .collect(Collectors.groupingBy(Attraction::getDestinationId, Collectors.counting()));
        List<Map<String, Object>> topCities = byDest.entrySet().stream()
                .sorted(Map.Entry.<Integer, Long>comparingByValue().reversed())
                .limit(10)
                .map(e -> {
                    Destination d = destMap.get(e.getKey());
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("city", d.getName());
                    m.put("province", d.getProvince() == null ? "" : d.getProvince());
                    m.put("count", e.getValue());
                    return m;
                }).collect(Collectors.toList());

        // ==================== 景区等级 / 遗产类别构成 ====================
        // 含"5A景区"标签的记录取其遗产类别标签（文化遗产/自然与文化双遗产/世界遗产…），
        // 无遗产类别的归为"一般5A景区"；爬虫名录之外的种子数据归为"其他景点"
        Map<String, Long> levelDist = new LinkedHashMap<>();
        for (Attraction a : attractions) {
            List<String> tags = parseTags(a.getTags());
            if (!tags.contains("5A景区")) {
                levelDist.merge("其他景点", 1L, Long::sum);
                continue;
            }
            String level = tags.stream()
                    .filter(t -> !"5A景区".equals(t) && (t.contains("遗产") || t.contains("景区")))
                    .findFirst()
                    .orElse("一般5A景区");
            levelDist.merge(level, 1L, Long::sum);
        }

        // ==================== 评定年份趋势（从描述/名称不可得，改用最新收录） ====================
        List<Map<String, Object>> newest = attractionService.list(new LambdaQueryWrapper<Attraction>()
                        .eq(Attraction::getStatus, 1)
                        .orderByDesc(Attraction::getAttractionId)
                        .last("limit 12"))
                .stream().map(a -> {
                    Destination d = a.getDestinationId() == null ? null : destMap.get(a.getDestinationId());
                    Map<String, Object> m = new LinkedHashMap<String, Object>();
                    m.put("name", a.getName());
                    m.put("province", d == null || d.getProvince() == null ? ""
                            : PROVINCE_ALIAS.getOrDefault(d.getProvince(), d.getProvince()));
                    return m;
                }).collect(Collectors.toList());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalAttractions", attractions.size());
        data.put("provinceCount", provinces.size());
        data.put("cityCount", destMap.size());
        data.put("provinces", provinces);
        data.put("topViews", topViews);
        data.put("topCities", topCities);
        data.put("levelDist", levelDist);
        data.put("newest", newest);
        return Result.ok(data);
    }

    /**
     * 大屏统计扩展：旅游趋势 + 用户偏好分析
     *  - trend：近 30 日每日浏览/收藏/点赞/想去行为量（缺失日期补 0）
     *  - categoryPref：全站兴趣分布（景点分类 × 浏览热度、收录量）
     *  - favPref：用户收藏偏好（收藏的景点按分类聚合）
     *  - profile：用户画像（出行方式/偏好季节/消费水平分布）
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        Map<String, Object> data = new LinkedHashMap<>();

        // ==================== 近 30 日行为趋势 ====================
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(29);
        List<UserBehavior> behaviors = userBehaviorService.list(new LambdaQueryWrapper<UserBehavior>()
                .ge(UserBehavior::getCreateTime, start.atStartOfDay()));
        DateTimeFormatter dayFmt = DateTimeFormatter.ofPattern("MM-dd");
        // date -> (actionType -> count)
        Map<LocalDate, Map<String, Long>> byDay = new LinkedHashMap<>();
        for (UserBehavior b : behaviors) {
            if (b.getCreateTime() == null || b.getActionType() == null) {
                continue;
            }
            byDay.computeIfAbsent(b.getCreateTime().toLocalDate(), k -> new LinkedHashMap<>())
                    .merge(b.getActionType(), 1L, Long::sum);
        }
        List<String> dates = new ArrayList<>();
        List<Long> views = new ArrayList<>(), favorites = new ArrayList<>(),
                likes = new ArrayList<>(), wants = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            LocalDate day = start.plusDays(i);
            Map<String, Long> acts = byDay.getOrDefault(day, Map.of());
            dates.add(day.format(dayFmt));
            views.add(acts.getOrDefault("view", 0L));
            favorites.add(acts.getOrDefault("favorite", 0L));
            likes.add(acts.getOrDefault("like", 0L));
            wants.add(acts.getOrDefault("want", 0L));
        }
        Map<String, Object> trend = new LinkedHashMap<>();
        trend.put("dates", dates);
        trend.put("views", views);
        trend.put("favorites", favorites);
        trend.put("likes", likes);
        trend.put("wants", wants);
        data.put("trend", trend);

        // ==================== 全站兴趣分布（景点分类 × 浏览热度） ====================
        Map<Integer, String> catNames = categoryService.list().stream()
                .filter(c -> "attraction".equals(c.getType()))
                .collect(Collectors.toMap(Category::getCategoryId, Category::getName, (a, b) -> a));
        Map<Integer, long[]> catAgg = new LinkedHashMap<>(); // categoryId -> [views, count]
        for (Attraction a : attractionService.list(new LambdaQueryWrapper<Attraction>()
                .eq(Attraction::getStatus, 1))) {
            if (a.getCategoryId() == null) {
                continue;
            }
            long[] agg = catAgg.computeIfAbsent(a.getCategoryId(), k -> new long[2]);
            agg[0] += a.getViewCount() == null ? 0 : a.getViewCount();
            agg[1] += 1;
        }
        List<Map<String, Object>> categoryPref = catAgg.entrySet().stream()
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("category", catNames.getOrDefault(e.getKey(), "其他"));
                    m.put("views", e.getValue()[0]);
                    m.put("count", e.getValue()[1]);
                    return m;
                })
                .sorted(Comparator.comparing((Map<String, Object> m) -> ((Number) m.get("views")).longValue()).reversed())
                .collect(Collectors.toList());
        data.put("categoryPref", categoryPref);

        // ==================== 收藏偏好（收藏的景点按分类） ====================
        Map<Integer, Integer> favCount = new LinkedHashMap<>();
        List<UserFavorite> favAttractions = userFavoriteService.list(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getItemType, "attraction"));
        if (!favAttractions.isEmpty()) {
            Map<Integer, Attraction> attrMap = attractionService.listByIds(
                            favAttractions.stream().map(UserFavorite::getItemId).toList()).stream()
                    .collect(Collectors.toMap(Attraction::getAttractionId, a -> a, (a, b) -> a));
            for (UserFavorite f : favAttractions) {
                Attraction a = attrMap.get(f.getItemId());
                if (a != null && a.getCategoryId() != null) {
                    favCount.merge(a.getCategoryId(), 1, Integer::sum);
                }
            }
        }
        List<Map<String, Object>> favPref = favCount.entrySet().stream()
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("category", catNames.getOrDefault(e.getKey(), "其他"));
                    m.put("count", e.getValue());
                    return m;
                })
                .sorted(Comparator.comparing((Map<String, Object> m) -> ((Number) m.get("count")).intValue()).reversed())
                .collect(Collectors.toList());
        data.put("favPref", favPref);

        // ==================== 用户画像（偏好表） ====================
        List<UserPreference> prefs = userPreferenceService.list();
        Map<String, Long> travelStyle = new LinkedHashMap<>();
        Map<String, Long> season = new LinkedHashMap<>();
        Map<String, Long> budget = new LinkedHashMap<>();
        for (UserPreference p : prefs) {
            if (p.getTravelStyle() != null) {
                travelStyle.merge(p.getTravelStyle(), 1L, Long::sum);
            }
            if (p.getPreferredSeason() != null) {
                season.merge(p.getPreferredSeason(), 1L, Long::sum);
            }
            if (p.getBudgetLevel() != null) {
                String label = switch (p.getBudgetLevel()) {
                    case 1 -> "经济型";
                    case 2 -> "舒适型";
                    case 3 -> "品质型";
                    default -> "未知";
                };
                budget.merge(label, 1L, Long::sum);
            }
        }
        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("travelStyle", travelStyle);
        profile.put("season", season);
        profile.put("budget", budget);
        profile.put("userCount", prefs.size());
        data.put("profile", profile);
        return Result.ok(data);
    }

    private List<String> parseTags(String json) {
        try {
            if (json == null || json.isBlank()) return List.of();
            return com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
                    .readValue(json, new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private static Map<String, String> buildAlias() {
        String[][] pairs = {
                {"北京市", "北京"}, {"天津市", "天津"}, {"上海市", "上海"}, {"重庆市", "重庆"},
                {"河北省", "河北"}, {"山西省", "山西"}, {"辽宁省", "辽宁"}, {"吉林省", "吉林"},
                {"黑龙江省", "黑龙江"}, {"江苏省", "江苏"}, {"浙江省", "浙江"}, {"安徽省", "安徽"},
                {"福建省", "福建"}, {"江西省", "江西"}, {"山东省", "山东"}, {"河南省", "河南"},
                {"湖北省", "湖北"}, {"湖南省", "湖南"}, {"广东省", "广东"}, {"海南省", "海南"},
                {"四川省", "四川"}, {"贵州省", "贵州"}, {"云南省", "云南"}, {"陕西省", "陕西"},
                {"甘肃省", "甘肃"}, {"青海省", "青海"}, {"台湾省", "台湾"},
                {"内蒙古自治区", "内蒙古"}, {"广西壮族自治区", "广西"}, {"西藏自治区", "西藏"},
                {"宁夏回族自治区", "宁夏"}, {"新疆维吾尔自治区", "新疆"},
                {"香港特别行政区", "香港"}, {"澳门特别行政区", "澳门"},
        };
        Map<String, String> map = new LinkedHashMap<>();
        for (String[] p : pairs) {
            map.put(p[0], p[1]);
        }
        return map;
    }
}
