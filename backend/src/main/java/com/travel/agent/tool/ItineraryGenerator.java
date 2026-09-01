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
 * AI 行程生成器：根据目的地/天数/偏好挑选景点，生成 travel_route + route_attraction 落库
 * 供 Agent 的 create_itinerary 工具调用，生成的是"草稿"路线，用户可在后台/前台再调整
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
     * @return 生成结果摘要（供 LLM 组织最终回复）
     */
    @Transactional(rollbackFor = Exception.class)
    public String generate(Integer userId, String destinationName, int days, String preference) {
        if (days < 1 || days > 7) {
            days = Math.max(1, Math.min(days, 7));
        }
        Destination destination = resolveDestination(destinationName);

        // 候选景点：优先目的地内；带偏好时偏好分类优先，其次按评分、热度排序
        List<Attraction> pool = attractionService.list(new LambdaQueryWrapper<Attraction>()
                .eq(Attraction::getStatus, 1)
                .eq(destination != null, Attraction::getDestinationId,
                        destination == null ? null : destination.getDestinationId())
                .orderByDesc(Attraction::getRating)
                .orderByDesc(Attraction::getViewCount));
        if (pool.isEmpty() && destination == null) {
            return "{\"error\":\"没有找到可选景点，无法生成行程\"}";
        }
        if (pool.isEmpty()) {
            // 目的地没有景点则放开到全部，保证有产出
            pool = attractionService.list(new LambdaQueryWrapper<Attraction>()
                    .eq(Attraction::getStatus, 1)
                    .orderByDesc(Attraction::getRating));
        }
        if (StrUtil.isNotBlank(preference)) {
            pool.sort(Comparator
                    .comparing((Attraction a) -> categoryNameMatches(a, preference) ? 0 : 1)
                    .thenComparing(a -> a.getRating() == null ? BigDecimal.ZERO : a.getRating(),
                            Comparator.reverseOrder()));
        }

        int need = days * SPOTS_PER_DAY;
        List<Attraction> picked = pool.subList(0, Math.min(need, pool.size()));

        // 组装路线
        String destLabel = destination == null ? StrUtil.blankToDefault(destinationName, "综合") : destination.getName();
        TravelRoute route = new TravelRoute();
        route.setTitle(destLabel + days + "日游 · AI 智能定制");
        route.setDestinationId(destination == null ? null : destination.getDestinationId());
        route.setUserId(userId);
        route.setDescription("由 AI 智能体根据偏好「" + StrUtil.blankToDefault(preference, "通用观光") + "」自动规划的"
                + days + "日行程（门票合计约 " + picked.stream()
                .map(a -> a.getTicketPrice() == null ? BigDecimal.ZERO : a.getTicketPrice())
                .reduce(BigDecimal.ZERO, BigDecimal::add) + " 元/人，不含住宿与交通），可自行调整。");
        route.setDays(days);
        route.setDifficulty(days <= 2 ? 1 : 2);
        route.setVersion(1);
        route.setStatus(1); // AI 生成直接发布可见
        routeService.save(route);

        // 逐日分配：第 N 天取第 N 段切片，每天内按切片顺序编排
        BigDecimal total = BigDecimal.ZERO;
        List<RouteAttraction> items = new ArrayList<>();
        for (int day = 1; day <= days; day++) {
            int from = (day - 1) * SPOTS_PER_DAY;
            if (from >= picked.size()) {
                break;
            }
            List<Attraction> daySpots = picked.subList(from, Math.min(from + SPOTS_PER_DAY, picked.size()));
            double[] durations = {3.0, 2.0, 2.5};
            for (int i = 0; i < daySpots.size(); i++) {
                Attraction a = daySpots.get(i);
                RouteAttraction item = new RouteAttraction();
                item.setRouteId(route.getRouteId());
                item.setAttractionId(a.getAttractionId());
                item.setDayNumber(day);
                item.setVisitOrder(i + 1);
                item.setDuration(BigDecimal.valueOf(durations[i % durations.length]));
                items.add(item);
                total = total.add(a.getTicketPrice() == null ? BigDecimal.ZERO
                        : a.getTicketPrice().multiply(BigDecimal.valueOf(durations[i % durations.length] > 0 ? 1 : 1)));
            }
        }
        if (!items.isEmpty()) {
            routeAttractionService.saveBatch(items);
        }
        route.setTotalCost(total);
        routeService.updateById(route);

        // 生成供 LLM 引用的摘要
        Map<Integer, List<RouteAttraction>> byDay = items.stream()
                .collect(Collectors.groupingBy(RouteAttraction::getDayNumber));
        StringBuilder summary = new StringBuilder();
        summary.append(String.format("{\"success\":true,\"routeId\":%d,\"title\":\"%s\",\"days\":%d,\"plan\":[",
                route.getRouteId(), route.getTitle(), days));
        for (int day = 1; day <= byDay.size(); day++) {
            summary.append("\"第").append(day).append("天：");
            List<RouteAttraction> spots = byDay.get(day);
            for (int i = 0; i < spots.size(); i++) {
                Attraction a = findById(picked, spots.get(i).getAttractionId());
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
        log.info("AI 生成行程 routeId={} userId={} days={}", route.getRouteId(), userId, days);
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

    private Destination resolveDestination(String name) {
        if (StrUtil.isBlank(name)) {
            return null;
        }
        return destinationService.list(new LambdaQueryWrapper<Destination>()
                        .like(Destination::getName, name.trim())).stream()
                .findFirst()
                .orElseGet(() -> destinationService.list().stream()
                        .filter(d -> name.contains(d.getName()) || d.getName().contains(name.trim()))
                        .findFirst().orElse(null));
    }
}
