package com.travel.agent.tool;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.travel.entity.Attraction;
import com.travel.entity.Destination;
import com.travel.entity.RouteAttraction;
import com.travel.entity.TravelRoute;
import com.travel.service.AttractionService;
import com.travel.service.DestinationService;
import com.travel.service.RouteAttractionService;
import com.travel.service.TravelRouteService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 行程生成器（规则版，作为大模型规划的兜底）：
 * 根据目的地/天数/偏好挑选景点，生成 travel_route + route_attraction 落库。
 * 目的地解析支持「省份」展开（如"江苏"→ 苏州/南京等全部城市目的地），修复了
 * 旧版只按名称匹配导致省份解析为空、景点池退化成全国高分景点的选点错误。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ItineraryGenerator {

    /** 每天安排的景点数 */
    private static final int SPOTS_PER_DAY = 3;

    private final DestinationService destinationService;
    private final AttractionService attractionService;
    private final TravelRouteService routeService;
    private final RouteAttractionService routeAttractionService;

    /**
     * 解析目的地为目的地集合：支持城市名精确/模糊匹配，也支持省份名展开为该省全部城市目的地。
     */
    public List<Destination> resolveDestinations(String name) {
        if (StrUtil.isBlank(name)) {
            return List.of();
        }
        String key = name.trim();
        // 1. 名称模糊匹配（城市名，如"苏州""杭州"）
        List<Destination> byName = destinationService.list(new LambdaQueryWrapper<Destination>()
                .like(Destination::getName, key));
        if (!byName.isEmpty()) {
            return byName;
        }
        // 2. 省份匹配（如"江苏"→ 该省全部城市目的地）
        List<Destination> byProvince = destinationService.list(new LambdaQueryWrapper<Destination>()
                .eq(Destination::getProvince, key));
        if (!byProvince.isEmpty()) {
            return byProvince;
        }
        // 3. 反向包含（目的地名包含关键词或关键词包含目的地名）
        return destinationService.list().stream()
                .filter(d -> key.contains(d.getName()) || d.getName().contains(key))
                .collect(Collectors.toList());
    }

    /**
     * 候选景点池：目的地（含省份展开）下已发布景点，按评分、热度排序。
     * 目的地无命中景点时放开到全国高分景点，保证有产出。
     */
    public List<Attraction> candidateAttractions(String destinationName) {
        List<Destination> scope = resolveDestinations(destinationName);
        List<Attraction> pool = attractionService.list(new LambdaQueryWrapper<Attraction>()
                .eq(Attraction::getStatus, 1)
                .in(!scope.isEmpty(), Attraction::getDestinationId,
                        scope.stream().map(Destination::getDestinationId).toList())
                .orderByDesc(Attraction::getRating)
                .orderByDesc(Attraction::getViewCount));
        if (pool.isEmpty()) {
            pool = attractionService.list(new LambdaQueryWrapper<Attraction>()
                    .eq(Attraction::getStatus, 1)
                    .orderByDesc(Attraction::getRating));
        }
        return pool;
    }

    /**
     * 规则版生成（大模型不可用时的兜底）：按评分/热度/偏好排序取前 N 个景点，均匀分到每天。
     *
     * @return 生成结果摘要 JSON（供调用方组织回复）
     */
    @Transactional(rollbackFor = Exception.class)
    public String generate(Integer userId, String destinationName, int days, String preference) {
        days = clampDays(days);
        List<Destination> scope = resolveDestinations(destinationName);
        List<Attraction> pool = candidateAttractions(destinationName);
        if (pool.isEmpty()) {
            return "{\"error\":\"没有找到可选景点，无法生成行程\"}";
        }
        if (StrUtil.isNotBlank(preference)) {
            pool.sort(Comparator
                    .comparing((Attraction a) -> categoryNameMatches(a, preference) ? 0 : 1)
                    .thenComparing(a -> a.getRating() == null ? BigDecimal.ZERO : a.getRating(),
                            Comparator.reverseOrder()));
        }

        int need = days * SPOTS_PER_DAY;
        List<Attraction> picked = pool.subList(0, Math.min(need, pool.size()));
        // 按每天 SPOTS_PER_DAY 个切分
        List<List<Attraction>> byDay = new ArrayList<>();
        for (int i = 0; i < picked.size(); i += SPOTS_PER_DAY) {
            byDay.add(new ArrayList<>(picked.subList(i, Math.min(i + SPOTS_PER_DAY, picked.size()))));
        }
        String destLabel = StrUtil.blankToDefault(destinationName,
                scope.isEmpty() ? "综合" : scope.get(0).getName());
        String title = destLabel + days + "日游 · AI 智能定制";
        String desc = "由 AI 智能体根据偏好「" + StrUtil.blankToDefault(preference, "通用观光") + "」自动规划的"
                + days + "日行程，可自行调整。";
        Integer destId = scope.isEmpty() ? null : scope.get(0).getDestinationId();
        String summary = persist(userId, destId, title, desc, days, byDay);
        log.info("AI 生成行程(规则版) userId={} days={}", userId, days);
        return summary;
    }

    /**
     * 大模型规划版落库：接收按天分组的景点 ID（已由调用方校验存在于候选池），落库并返回摘要。
     *
     * @param dayAttractionIds 每天选中的景点 ID 列表（顺序即游览顺序）
     */
    @Transactional(rollbackFor = Exception.class)
    public String savePlanned(Integer userId, String destinationName, int days, String preference,
                              List<List<Integer>> dayAttractionIds, String title, String description) {
        days = clampDays(days);
        List<Destination> scope = resolveDestinations(destinationName);
        List<Attraction> pool = candidateAttractions(destinationName);
        if (pool.isEmpty() || dayAttractionIds == null || dayAttractionIds.isEmpty()) {
            return "{\"error\":\"没有找到可选景点，无法生成行程\"}";
        }
        Map<Integer, Attraction> poolMap = pool.stream()
                .collect(Collectors.toMap(Attraction::getAttractionId, a -> a, (a, b) -> a));
        // 映射为按天分组的 Attraction，丢弃不在候选池的非法 ID（防模型幻觉）
        List<List<Attraction>> byDay = new ArrayList<>();
        for (List<Integer> ids : dayAttractionIds) {
            List<Attraction> daySpots = new ArrayList<>();
            for (Integer id : ids) {
                Attraction a = poolMap.get(id);
                if (a != null) {
                    daySpots.add(a);
                }
            }
            if (!daySpots.isEmpty()) {
                byDay.add(daySpots);
            }
        }
        if (byDay.isEmpty()) {
            return "{\"error\":\"规划结果无有效景点，请重试\"}";
        }
        String destLabel = StrUtil.blankToDefault(destinationName, scope.isEmpty() ? "综合" : scope.get(0).getName());
        String finalTitle = StrUtil.blankToDefault(title, destLabel + days + "日游 · AI 智能定制");
        String finalDesc = StrUtil.blankToDefault(description,
                "由 AI 智能体根据偏好「" + StrUtil.blankToDefault(preference, "通用观光") + "」深度规划的"
                        + days + "日行程，可自行调整。");
        // 目的地归属：取模型实际选中景点中出现最多的 destinationId（省份展开时避免错配到第一个城市）
        Integer destId = byDay.stream().flatMap(List::stream)
                .filter(a -> a.getDestinationId() != null)
                .collect(Collectors.groupingBy(Attraction::getDestinationId, Collectors.counting()))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(scope.isEmpty() ? null : scope.get(0).getDestinationId());
        String summary = persist(userId, destId, finalTitle, finalDesc, days, byDay);
        log.info("AI 生成行程(大模型规划版) userId={} days={} 实际天数={}", userId, days, byDay.size());
        return summary;
    }

    /** 统一落库：写 travel_route + route_attraction，返回结果摘要 JSON */
    private String persist(Integer userId, Integer destinationId, String title, String description,
                           int days, List<List<Attraction>> byDay) {
        List<Attraction> flat = byDay.stream().flatMap(List::stream).collect(Collectors.toList());
        TravelRoute route = new TravelRoute();
        route.setTitle(title);
        route.setDestinationId(destinationId);
        route.setUserId(userId);
        route.setDescription(description);
        route.setDays(days);
        route.setDifficulty(days <= 2 ? 1 : 2);
        route.setVersion(1);
        route.setStatus(1); // AI 生成直接发布可见
        routeService.save(route);

        BigDecimal total = BigDecimal.ZERO;
        List<RouteAttraction> items = new ArrayList<>();
        double[] durations = {3.0, 2.0, 2.5};
        for (int day = 1; day <= byDay.size(); day++) {
            List<Attraction> daySpots = byDay.get(day - 1);
            for (int i = 0; i < daySpots.size(); i++) {
                Attraction a = daySpots.get(i);
                RouteAttraction item = new RouteAttraction();
                item.setRouteId(route.getRouteId());
                item.setAttractionId(a.getAttractionId());
                item.setDayNumber(day);
                item.setVisitOrder(i + 1);
                item.setDuration(BigDecimal.valueOf(durations[i % durations.length]));
                items.add(item);
                total = total.add(a.getTicketPrice() == null ? BigDecimal.ZERO : a.getTicketPrice());
            }
        }
        if (!items.isEmpty()) {
            routeAttractionService.saveBatch(items);
        }
        route.setTotalCost(total);
        routeService.updateById(route);
        return buildSummary(route, days, items, flat);
    }

    private int clampDays(int days) {
        return Math.max(1, Math.min(days, 7));
    }

    /** 组装落库后的结果摘要 JSON（供大模型组织回复 / 前端跳转） */
    String buildSummary(TravelRoute route, int days, List<RouteAttraction> items, List<Attraction> pool) {
        Map<Integer, List<RouteAttraction>> byDay = items.stream()
                .collect(Collectors.groupingBy(RouteAttraction::getDayNumber));
        StringBuilder summary = new StringBuilder();
        summary.append(String.format("{\"success\":true,\"routeId\":%d,\"title\":\"%s\",\"days\":%d,\"plan\":[",
                route.getRouteId(), route.getTitle(), days));
        for (int day = 1; day <= byDay.size(); day++) {
            summary.append("\"第").append(day).append("天：");
            List<RouteAttraction> spots = byDay.get(day);
            for (int i = 0; i < spots.size(); i++) {
                Attraction a = findById(pool, spots.get(i).getAttractionId());
                summary.append(a == null ? spots.get(i).getAttractionId() : a.getName())
                        .append("(").append(spots.get(i).getDuration()).append("小时)");
                if (i < spots.size() - 1) {
                    summary.append(" -> ");
                }
            }
            summary.append("\"");
            if (day < byDay.size()) {
                summary.append(",");
            }
        }
        summary.append("]}");
        return summary.toString();
    }

    private Attraction findById(List<Attraction> pool, Integer id) {
        return pool.stream().filter(a -> a.getAttractionId().equals(id)).findFirst().orElse(null);
    }

    private boolean categoryNameMatches(Attraction a, String preference) {
        // 简单关键词匹配：偏好词与景点标签/名称任一命中即视为匹配
        String hay = StrUtil.nullToEmpty(a.getName()) + StrUtil.nullToEmpty(a.getTags());
        return StrUtil.isNotBlank(preference) && hay.contains(preference.trim());
    }
}
