package com.travel.agent.tool;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.travel.entity.Destination;
import com.travel.entity.TravelNote;
import com.travel.entity.UserPreference;
import com.travel.service.AgentConfigService;
import com.travel.service.AmapService;
import com.travel.service.AttractionService;
import com.travel.service.DestinationService;
import com.travel.service.HotelBookingService;
import com.travel.service.HotelService;
import com.travel.service.OrderService;
import com.travel.service.RestaurantService;
import com.travel.service.TravelNewsService;
import com.travel.service.TravelNoteService;
import com.travel.service.TravelRouteService;
import com.travel.service.UserFavoriteService;
import com.travel.service.UserPreferenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Spring AI 原生工具集（@Tool 声明式函数调用）—— 对齐 TravelGenius 双引擎六大模块。
 * 由框架自动完成"模型发起调用 → 执行 → 结果回传"全轮次；
 * 每次对话通过 ToolCallRecorder 记录本轮实际使用的工具，供审计落库。
 * 返回 JSON 带 entity_type/entity_id，前端渲染为可跳转的平台卡片（🅿️来源标签）。
 *
 * 平台数据操作能力：检索类（景点/酒店/美食/路线/攻略/资讯/目的地/天气）+
 * 用户数据类（偏好/收藏/订单）+ 写入类（生成行程保存到旅游路线、生成攻略保存到旅游攻略）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SpringAiTools {

    private final AttractionService attractionService;
    private final HotelService hotelService;
    private final RestaurantService restaurantService;
    private final TravelRouteService routeService;
    private final TravelNoteService noteService;
    private final TravelNewsService newsService;
    private final DestinationService destinationService;
    private final LlmItineraryPlanner llmItineraryPlanner;
    private final ToolCallRecorder recorder;
    private final AmapService amapService;
    private final UserFavoriteService userFavoriteService;
    private final OrderService orderService;
    private final HotelBookingService hotelBookingService;
    private final UserPreferenceService userPreferenceService;
    private final AgentConfigService agentConfigService;

    @Tool(description = "检索旅游平台收录的真实景点（含分类/免费收费/想去人数/浏览量/门票/评分）。用户询问景点、查找、推荐游玩去处时必须先调用；返回为空表示平台未收录，此时才可用 AI 知识补全并标注🤖")
    public String searchAttractions(
            @ToolParam(description = "名称或主题关键词，可为空", required = false) String keyword,
            @ToolParam(description = "目的地名称，如：北京；可为空", required = false) String destinationName,
            @ToolParam(description = "返回数量，默认5，最大10", required = false) Integer limit) {
        recorder.record("search_attractions");
        return cn.hutool.json.JSONUtil.toJsonStr(ToolSearchHelpers.searchAttractions(
                attractionService, destinationService, keyword, destinationName, limit));
    }

    @Tool(description = "检索旅游平台收录的真实酒店（价格/位置/评分）。用户询问住宿、酒店时必须先调用；返回为空表示平台未收录，可用 AI 住宿策略补全并标注🤖")
    public String searchHotels(
            @ToolParam(description = "名称关键词，可为空", required = false) String keyword,
            @ToolParam(description = "目的地名称，可为空", required = false) String destinationName,
            @ToolParam(description = "返回数量，默认5，最大10", required = false) Integer limit) {
        recorder.record("search_hotels");
        return cn.hutool.json.JSONUtil.toJsonStr(ToolSearchHelpers.searchHotels(
                hotelService, destinationService, keyword, destinationName, limit));
    }

    @Tool(description = "检索旅游平台收录的真实旅游路线（天数/主题/预算/描述）。用户询问路线、行程参考、或生成方案需要路线骨架时调用；返回为空表示平台未收录该路线")
    public String searchRoutes(
            @ToolParam(description = "目的地名称，可为空", required = false) String destinationName,
            @ToolParam(description = "天数，如 2 表示两日游；可为空", required = false) Integer days,
            @ToolParam(description = "路线名称/主题关键词，可为空", required = false) String keyword,
            @ToolParam(description = "返回数量，默认3，最大10", required = false) Integer limit) {
        recorder.record("search_routes");
        return cn.hutool.json.JSONUtil.toJsonStr(ToolSearchHelpers.searchRoutes(
                routeService, destinationService, destinationName, days, keyword, limit));
    }

    @Tool(description = "检索旅游平台收录的真实餐饮美食（菜系/人均/位置/评分）。用户询问美食、餐厅、吃什么时必须先调用；返回为空表示平台未收录，可用 AI 美食策略补全并标注🤖")
    public String searchRestaurants(
            @ToolParam(description = "名称/菜系关键词，可为空", required = false) String keyword,
            @ToolParam(description = "目的地名称，可为空", required = false) String destinationName,
            @ToolParam(description = "返回数量，默认5，最大10", required = false) Integer limit) {
        recorder.record("search_restaurants");
        return cn.hutool.json.JSONUtil.toJsonStr(ToolSearchHelpers.searchRestaurants(
                restaurantService, destinationService, keyword, destinationName, limit));
    }

    @Tool(description = "检索旅游平台的用户攻略笔记（UGC：避坑/机位/最佳季节/预约技巧）。生成攻略、玩法建议或完善行程细节时调用")
    public String searchTravelGuides(
            @ToolParam(description = "关键词，如：故宫 避坑；可为空", required = false) String keyword,
            @ToolParam(description = "目的地名称，可为空", required = false) String destinationName,
            @ToolParam(description = "返回数量，默认3，最大10", required = false) Integer limit) {
        recorder.record("get_travel_guides");
        return cn.hutool.json.JSONUtil.toJsonStr(ToolSearchHelpers.searchNotes(
                noteService, destinationService, keyword, destinationName, limit));
    }

    @Tool(description = "检索旅游平台公告资讯（节庆活动/闭园限流/时效公告）。制定行程前建议调用以核实时效信息")
    public String getTravelNews(
            @ToolParam(description = "关键词，可为空", required = false) String keyword,
            @ToolParam(description = "目的地名称，可为空", required = false) String destinationName,
            @ToolParam(description = "返回数量，默认3，最大10", required = false) Integer limit) {
        recorder.record("get_travel_news");
        return cn.hutool.json.JSONUtil.toJsonStr(ToolSearchHelpers.searchNews(
                newsService, destinationService, keyword, destinationName, limit));
    }

    @Tool(description = "将编排好的多日行程一键保存到用户账户的旅游路线模块（用户明确要求保存行程/制定完整行程规划时调用）。保存成功后返回 routeId，可在回复中引导用户到【旅游路线】查看")
    public String createItinerary(
            @ToolParam(description = "目的地名称（必填），如：成都") String destinationName,
            @ToolParam(description = "天数，1-7，默认2", required = false) Integer days,
            @ToolParam(description = "用户提及的偏好，如：亲子/历史/美食；可为空", required = false) String preference) {
        recorder.record("create_itinerary");
        Integer userId = SessionContext.currentUserId();
        try {
            String result = llmItineraryPlanner.planAndSave(
                    userId,
                    destinationName,
                    days == null ? 2 : days,
                    StrUtil.nullToEmpty(preference));
            cn.hutool.log.Log.get().info("create_itinerary 结果: {}", StrUtil.maxLength(result, 200));
            return result;
        } catch (Exception e) {
            cn.hutool.log.Log.get().error("create_itinerary 工具异常", e);
            throw e;
        }
    }

    // ==================== 攻略保存（旅游攻略模块 travel_note） ====================

    @Tool(description = "将对话中生成的旅游攻略/游记直接保存到用户的旅游攻略模块（用户明确要求“保存攻略/存到我的攻略/发布这篇攻略”时调用）。内容应基于平台真实数据编写（Markdown 格式），保存成功返回 noteId，引导用户到【旅游攻略】查看")
    public String saveTravelGuide(
            @ToolParam(description = "攻略标题，如：成都2日美食之旅（30字以内）") String title,
            @ToolParam(description = "攻略正文（Markdown：含行程概览/每日安排/美食住宿推荐/实用贴士，先检索平台真实数据再编写）") String content,
            @ToolParam(description = "目的地名称，如：成都；可为空", required = false) String destinationName,
            @ToolParam(description = "标签，逗号分隔，如：亲子,美食；可为空", required = false) String tags) {
        recorder.record("save_travel_guide");
        Integer userId = SessionContext.currentUserId();
        if (userId == null) {
            return "{\"error\":\"用户未登录，无法保存攻略\"}";
        }
        try {
            TravelNote note = new TravelNote();
            note.setTitle(StrUtil.maxLength(StrUtil.trim(title), 50));
            note.setContent(content);
            note.setDestinationId(ToolSearchHelpers.resolveDestination(
                    destinationService, destinationName));
            // 标签：自动追加“AI生成”标识，便于区分 UGC 与 AI 产出
            List<String> tagList = new ArrayList<>();
            tagList.add("AI生成");
            if (StrUtil.isNotBlank(tags)) {
                for (String tag : tags.split("[,，]")) {
                    if (StrUtil.isNotBlank(tag) && tagList.size() < 5) {
                        tagList.add(tag.trim());
                    }
                }
            }
            note.setTags(JSONUtil.toJsonStr(tagList));
            TravelNote saved = noteService.publish(userId, note);
            log.info("save_travel_guide 保存成功 noteId={} title={}", saved.getNoteId(), saved.getTitle());
            return JSONUtil.toJsonStr(Map.of(
                    "success", true,
                    "noteId", saved.getNoteId(),
                    "title", saved.getTitle(),
                    "message", "攻略已保存到用户的【旅游攻略】模块，可引导用户前往查看"));
        } catch (Exception e) {
            log.error("save_travel_guide 工具异常", e);
            return "{\"error\":\"攻略保存失败：\"" + StrUtil.maxLength(e.getMessage(), 100) + "\"}";
        }
    }

    // ==================== 平台数据检索扩展 ====================

    @Tool(description = "检索旅游平台收录的目的地（省/市/简介/标签）。规划行程、确认目的地是否被平台收录时调用")
    public String searchDestinations(
            @ToolParam(description = "目的地名称关键词，如：成都；可为空", required = false) String keyword,
            @ToolParam(description = "返回数量，默认5，最大10", required = false) Integer limit) {
        recorder.record("search_destinations");
        int size = limit == null || limit < 1 ? 5 : Math.min(limit, 10);
        List<Destination> list = destinationService.list(new LambdaQueryWrapper<Destination>()
                .like(StrUtil.isNotBlank(keyword), Destination::getName, StrUtil.nullToEmpty(keyword))
                .last("LIMIT " + size));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Destination d : list) {
            Map<String, Object> item = new HashMap<>();
            item.put("entity_type", "destination");
            item.put("entity_id", d.getDestinationId());
            item.put("name", d.getName());
            item.put("province", d.getProvince());
            item.put("city", d.getCity());
            item.put("description", StrUtil.maxLength(StrUtil.nullToEmpty(d.getDescription()), 80));
            item.put("tags", d.getTags());
            result.add(item);
        }
        return JSONUtil.toJsonStr(result);
    }

    @Tool(description = "查询目的地实时天气（高德数据：温度/天气/湿度/风向风力）。用户询问天气、穿衣建议或制定出行计划时调用")
    public String getWeather(
            @ToolParam(description = "城市/目的地名称，如：北京") String destinationName) {
        recorder.record("get_weather");
        Map<String, Object> weather = amapService.weatherByCity(destinationName);
        if (weather == null) {
            return "{\"error\":\"暂无\"" + StrUtil.nullToEmpty(destinationName) + "\"的天气数据\"}";
        }
        return JSONUtil.toJsonStr(weather);
    }

    // ==================== 用户数据查询 ====================

    @Tool(description = "读取当前用户的旅行偏好（偏好类型/消费水平/出行方式/偏好季节）。个性化推荐、行程规划前建议调用")
    public String getUserPreference() {
        recorder.record("get_user_preference");
        Integer userId = SessionContext.currentUserId();
        if (userId == null) {
            return "{\"error\":\"用户未登录\"}";
        }
        UserPreference preference = userPreferenceService.getOne(
                new LambdaQueryWrapper<UserPreference>().eq(UserPreference::getUserId, userId));
        return preference == null ? "{\"message\":\"用户尚未设置偏好\"}" : JSONUtil.toJsonStr(preference);
    }

    @Tool(description = "查询当前用户的收藏列表（景点/酒店/美食/路线等）。用户询问“我收藏的/想去的”时调用")
    public String getUserFavorites(
            @ToolParam(description = "收藏类型：attraction/hotel/restaurant/route；可为空查全部", required = false) String itemType) {
        recorder.record("get_user_favorites");
        Integer userId = SessionContext.currentUserId();
        if (userId == null) {
            return "{\"error\":\"用户未登录\"}";
        }
        try {
            var page = userFavoriteService.pageMy(userId, StrUtil.blankToDefault(itemType, null), 1, 5);
            return JSONUtil.toJsonStr(Map.of("total", page.getTotal(), "items", page.getRecords()));
        } catch (Exception e) {
            return "{\"error\":\"收藏查询失败\"}";
        }
    }

    @Tool(description = "查询当前用户的订单概览（门票订单与酒店预订，含状态与金额）。用户询问“我的订单/行程安排”时调用")
    public String getMyOrders() {
        recorder.record("get_my_orders");
        Integer userId = SessionContext.currentUserId();
        if (userId == null) {
            return "{\"error\":\"用户未登录\"}";
        }
        try {
            Map<String, Object> result = new HashMap<>();
            result.put("ticketOrders", orderService.myPage(userId, null, 1, 5).getRecords());
            result.put("hotelBookings", hotelBookingService.myPage(userId, null, 1, 5).getRecords());
            return JSONUtil.toJsonStr(result);
        } catch (Exception e) {
            return "{\"error\":\"订单查询失败\"}";
        }
    }

    /**
     * 会话上下文：由 AgentService 在每次对话开始时绑定，结束时清理。
     * 供写入类工具（create_itinerary / save_travel_guide / 用户数据查询）拿到当前登录用户 ID。
     */
    public static final class SessionContext {
        private static final ThreadLocal<Integer> USER_ID = new ThreadLocal<>();

        public static void bind(Integer userId) {
            USER_ID.set(userId);
        }

        public static Integer currentUserId() {
            return USER_ID.get();
        }

        public static void clear() {
            USER_ID.remove();
        }
    }
}
