package com.travel.agent.tool;

import cn.hutool.core.util.StrUtil;
import com.travel.service.AttractionService;
import com.travel.service.DestinationService;
import com.travel.service.HotelService;
import com.travel.service.RestaurantService;
import com.travel.service.TravelNewsService;
import com.travel.service.TravelNoteService;
import com.travel.service.TravelRouteService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/**
 * Spring AI 原生工具集（@Tool 声明式函数调用）—— 对齐 TravelGenius 双引擎六大模块。
 * 由框架自动完成"模型发起调用 → 执行 → 结果回传"全轮次；
 * 每次对话通过 ToolCallRecorder 记录本轮实际使用的工具，供审计落库。
 * 返回 JSON 带 entity_type/entity_id，前端渲染为可跳转的平台卡片（🅿️来源标签）。
 */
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

    /**
     * 会话上下文：由 AgentService 在每次对话开始时绑定，结束时清理。
     * 供 create_itinerary 拿到当前登录用户 ID（工具方法无法从请求上下文获取）。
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
