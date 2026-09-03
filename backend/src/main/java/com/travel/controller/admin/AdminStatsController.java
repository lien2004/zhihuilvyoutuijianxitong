package com.travel.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.travel.common.Result;
import com.travel.entity.*;
import com.travel.service.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 管理端：数据看板统计（一次接口返回全部图表数据）
 * 包含：汇总卡片、热门景点TOP、目的地/分类分布、用户偏好雷达、近7天趋势、推荐效果
 */
@RestController
@RequestMapping("/api/admin/stats")
public class AdminStatsController {

    private final UserService userService;
    private final AttractionService attractionService;
    private final DestinationService destinationService;
    private final CategoryService categoryService;
    private final OrderService orderService;
    private final HotelBookingService bookingService;
    private final UserBehaviorService behaviorService;
    private final RecommendationService recommendationService;
    /** AI 任务审计已迁移至 PostgreSQL travel_agent 库（bean 名 aiJdbcClient，避免与主库自动装配混淆） */
    private final org.springframework.jdbc.core.simple.JdbcClient aiJdbcClient;

    public AdminStatsController(UserService userService,
                                AttractionService attractionService,
                                DestinationService destinationService,
                                CategoryService categoryService,
                                OrderService orderService,
                                HotelBookingService bookingService,
                                UserBehaviorService behaviorService,
                                RecommendationService recommendationService,
                                @Qualifier("aiJdbcClient")
                                org.springframework.jdbc.core.simple.JdbcClient aiJdbcClient) {
        this.userService = userService;
        this.attractionService = attractionService;
        this.destinationService = destinationService;
        this.categoryService = categoryService;
        this.orderService = orderService;
        this.bookingService = bookingService;
        this.behaviorService = behaviorService;
        this.recommendationService = recommendationService;
        this.aiJdbcClient = aiJdbcClient;
    }

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        Map<String, Object> data = new HashMap<>();

        // ==================== 顶部汇总卡片 ====================
        List<Order> orders = orderService.list();
        BigDecimal revenue = orders.stream()
                .filter(o -> o.getStatus() != null && (o.getStatus() == 1 || o.getStatus() == 3))
                .map(o -> o.getTotalAmount() == null ? BigDecimal.ZERO : o.getTotalAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, Object> summary = new HashMap<>();
        summary.put("userCount", userService.count());
        summary.put("attractionCount", attractionService.count());
        summary.put("orderCount", orders.size());
        summary.put("revenue", revenue);
        summary.put("bookingCount", bookingService.count());
        summary.put("agentTaskCount", pgAgentTaskCount());
        data.put("summary", summary);

        // ==================== 热门景点 TOP8 ====================
        List<Map<String, Object>> hot = attractionService.list(new LambdaQueryWrapper<Attraction>()
                        .eq(Attraction::getStatus, 1)
                        .orderByDesc(Attraction::getViewCount)
                        .last("limit 8")).stream()
                .map(a -> {
                    Map<String, Object> m = new HashMap<String, Object>();
                    m.put("name", a.getName());
                    m.put("viewCount", a.getViewCount());
                    return m;
                }).collect(Collectors.toList());
        data.put("hotAttractions", hot);

        // ==================== 目的地分布 & 分类分布 ====================
        List<Attraction> attractions = attractionService.list();
        Map<Integer, Long> byDest = attractions.stream()
                .collect(Collectors.groupingBy(Attraction::getDestinationId, Collectors.counting()));
        data.put("destinationDist", byDest.entrySet().stream()
                .map(e -> Map.of("name", destName(e.getKey()), "value", e.getValue()))
                .collect(Collectors.toList()));

        Map<Integer, Long> byCat = attractions.stream()
                .filter(a -> a.getCategoryId() != null)
                .collect(Collectors.groupingBy(Attraction::getCategoryId, Collectors.counting()));
        data.put("categoryDist", byCat.entrySet().stream()
                .map(e -> Map.of("name", catName(e.getKey()), "value", e.getValue()))
                .collect(Collectors.toList()));

        // ==================== 用户偏好雷达（各分类的行为交互量） ====================
        List<Category> attractionCats = categoryService.list(new LambdaQueryWrapper<Category>()
                .eq(Category::getType, "attraction").orderByAsc(Category::getSortOrder));
        List<UserBehavior> behaviors = behaviorService.list(new LambdaQueryWrapper<UserBehavior>()
                .eq(UserBehavior::getItemType, "attraction"));
        Map<Integer, Long> behaviorByAttraction = behaviors.stream()
                .collect(Collectors.groupingBy(UserBehavior::getItemId, Collectors.counting()));
        Map<Integer, Long> behaviorByCat = new HashMap<>();
        for (Attraction a : attractions) {
            if (a.getCategoryId() == null) continue;
            behaviorByCat.merge(a.getCategoryId(),
                    behaviorByAttraction.getOrDefault(a.getAttractionId(), 0L), Long::sum);
        }
        data.put("preferenceRadar", Map.of(
                "categories", attractionCats.stream().map(Category::getName).collect(Collectors.toList()),
                "values", attractionCats.stream()
                        .map(c -> behaviorByCat.getOrDefault(c.getCategoryId(), 0L))
                        .collect(Collectors.toList())));

        // ==================== 近7天趋势（订单量 & 用户行为量） ====================
        LocalDate today = LocalDate.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        List<String> days = new ArrayList<>();
        List<Long> orderTrend = new ArrayList<>();
        List<Long> behaviorTrend = new ArrayList<>();
        Map<String, Long> ordersByDay = orders.stream()
                .filter(o -> o.getCreateTime() != null)
                .collect(Collectors.groupingBy(o -> o.getCreateTime().toLocalDate().format(fmt), Collectors.counting()));
        Map<String, Long> behaviorsByDay = behaviors.stream()
                .filter(b -> b.getCreateTime() != null)
                .collect(Collectors.groupingBy(b -> b.getCreateTime().toLocalDate().format(fmt), Collectors.counting()));
        for (int i = 6; i >= 0; i--) {
            String day = today.minusDays(i).format(fmt);
            days.add(day);
            orderTrend.add(ordersByDay.getOrDefault(day, 0L));
            behaviorTrend.add(behaviorsByDay.getOrDefault(day, 0L));
        }
        data.put("trend", Map.of("days", days, "orders", orderTrend, "behaviors", behaviorTrend));

        // ==================== 推荐效果 & Agent 运行情况 ====================
        long recTotal = recommendationService.count();
        long recClicked = recommendationService.count(new LambdaQueryWrapper<Recommendation>()
                .eq(Recommendation::getIsClicked, 1));
        // Agent 统计来自 PostgreSQL travel_agent.agent_task
        long agentTasks = pgAgentTaskCount();
        Double avgMs = aiJdbcClient.sql(
                        "SELECT AVG(duration) FROM agent_task WHERE duration IS NOT NULL")
                .query(Double.class).optional().orElse(0.0);
        data.put("recommendEffect", Map.of(
                "total", recTotal,
                "clicked", recClicked,
                "clickRate", recTotal == 0 ? 0 : Math.round(recClicked * 1000.0 / recTotal) / 10.0,
                "agentTasks", agentTasks,
                "agentAvgDuration", Math.round((avgMs == null ? 0 : avgMs) * 10) / 10.0));

        return Result.ok(data);
    }

    /** PG agent_task 总数（AI 审计已迁 PG） */
    private long pgAgentTaskCount() {
        return aiJdbcClient.sql("SELECT COUNT(*) FROM agent_task")
                .query(Long.class).single();
    }

    private String destName(Integer id) {
        if (id == null) return "未分配";
        Destination d = destinationService.getById(id);
        return d == null ? "未分配" : d.getName();
    }

    private String catName(Integer id) {
        if (id == null) return "未分类";
        Category c = categoryService.getById(id);
        return c == null ? "未分类" : c.getName();
    }
}
