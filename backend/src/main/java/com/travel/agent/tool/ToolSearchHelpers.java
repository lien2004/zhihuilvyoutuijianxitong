package com.travel.agent.tool;

import cn.hutool.core.convert.Convert;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.travel.entity.Attraction;
import com.travel.entity.Destination;
import com.travel.entity.Hotel;
import com.travel.entity.Restaurant;
import com.travel.entity.TravelNews;
import com.travel.entity.TravelNote;
import com.travel.entity.TravelRoute;
import com.travel.service.AttractionService;
import com.travel.service.DestinationService;
import com.travel.service.HotelService;
import com.travel.service.RestaurantService;
import com.travel.service.TravelNewsService;
import com.travel.service.TravelNoteService;
import com.travel.service.TravelRouteService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 工具查询辅助：复用既有 Service 的分页查询。
 * 返回字段带 entity_type/entity_id，供前端渲染可跳转的平台卡片（🅿️）。
 */
public final class ToolSearchHelpers {

    private ToolSearchHelpers() {
    }

    public static List<Map<String, Object>> searchAttractions(AttractionService attractionService,
                                                       DestinationService destinationService,
                                                       String keyword, String destinationName, Integer limit) {
        Integer destinationId = resolveDestination(destinationService, destinationName);
        int size = limit == null || limit < 1 ? 3 : Math.min(limit, 10);
        IPage<Attraction> page = attractionService.pageQuery(1, size,
                Convert.toStr(keyword, ""), destinationId, null, "rating");
        Map<Integer, String> destNames = destNameMap(destinationService);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Attraction a : page.getRecords()) {
            Map<String, Object> item = new HashMap<>();
            item.put("entity_type", "attraction");
            item.put("entity_id", a.getAttractionId());
            item.put("name", a.getName());
            item.put("destination", destNames.getOrDefault(a.getDestinationId(), "未知"));
            item.put("ticket_price", a.getTicketPrice());
            item.put("free", a.getTicketPrice() == null || a.getTicketPrice().signum() == 0);
            item.put("rating", a.getRating());
            item.put("want_count", a.getWantCount());
            item.put("view_count", a.getViewCount());
            item.put("tags", a.getTags());
            item.put("open_time", a.getOpenTime());
            result.add(item);
        }
        return result;
    }

    public static List<Map<String, Object>> searchHotels(HotelService hotelService,
                                                  DestinationService destinationService,
                                                  String keyword, String destinationName, Integer limit) {
        Integer destinationId = resolveDestination(destinationService, destinationName);
        int size = limit == null || limit < 1 ? 3 : Math.min(limit, 10);
        IPage<Hotel> page = hotelService.pageQuery(1, size,
                Convert.toStr(keyword, ""), destinationId, null, "rating");
        Map<Integer, String> destNames = destNameMap(destinationService);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Hotel h : page.getRecords()) {
            Map<String, Object> item = new HashMap<>();
            item.put("entity_type", "hotel");
            item.put("entity_id", h.getHotelId());
            item.put("name", h.getName());
            item.put("destination", destNames.getOrDefault(h.getDestinationId(), "未知"));
            item.put("price_per_night", h.getPrice());
            item.put("rating", h.getRating());
            item.put("address", h.getAddress());
            item.put("tags", h.getTags());
            result.add(item);
        }
        return result;
    }

    /** 平台路线检索（目的地 + 天数 + 关键词三维匹配） */
    public static List<Map<String, Object>> searchRoutes(TravelRouteService routeService,
                                                         DestinationService destinationService,
                                                         String destinationName, Integer days,
                                                         String keyword, Integer limit) {
        Integer destinationId = resolveDestination(destinationService, destinationName);
        int size = limit == null || limit < 1 ? 3 : Math.min(limit, 10);
        LambdaQueryWrapper<TravelRoute> qw = new LambdaQueryWrapper<TravelRoute>()
                .eq(TravelRoute::getStatus, 1)
                .eq(destinationId != null, TravelRoute::getDestinationId, destinationId)
                .eq(days != null && days > 0, TravelRoute::getDays, days)
                .like(Convert.toStr(keyword, "").isBlank() ? false : true,
                        TravelRoute::getTitle, Convert.toStr(keyword, ""))
                .orderByDesc(TravelRoute::getVersion)
                .orderByDesc(TravelRoute::getRouteId);
        IPage<TravelRoute> page = routeService.page(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, size), qw);
        Map<Integer, String> destNames = destNameMap(destinationService);
        List<Map<String, Object>> result = new ArrayList<>();
        for (TravelRoute r : page.getRecords()) {
            Map<String, Object> item = new HashMap<>();
            item.put("entity_type", "route");
            item.put("entity_id", r.getRouteId());
            item.put("name", r.getTitle());
            item.put("destination", destNames.getOrDefault(r.getDestinationId(), "未知"));
            item.put("days", r.getDays());
            item.put("total_cost", r.getTotalCost());
            item.put("difficulty", r.getDifficulty());
            item.put("description", r.getDescription());
            result.add(item);
        }
        return result;
    }

    /** 平台餐饮检索 */
    public static List<Map<String, Object>> searchRestaurants(RestaurantService restaurantService,
                                                              DestinationService destinationService,
                                                              String keyword, String destinationName, Integer limit) {
        Integer destinationId = resolveDestination(destinationService, destinationName);
        int size = limit == null || limit < 1 ? 3 : Math.min(limit, 10);
        IPage<Restaurant> page = restaurantService.pageQuery(1, size,
                Convert.toStr(keyword, ""), destinationId, null, "rating");
        Map<Integer, String> destNames = destNameMap(destinationService);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Restaurant r : page.getRecords()) {
            Map<String, Object> item = new HashMap<>();
            item.put("entity_type", "restaurant");
            item.put("entity_id", r.getRestaurantId());
            item.put("name", r.getName());
            item.put("destination", destNames.getOrDefault(r.getDestinationId(), "未知"));
            item.put("avg_price", r.getAvgPrice());
            item.put("rating", r.getRating());
            item.put("address", r.getAddress());
            item.put("tags", r.getTags());
            result.add(item);
        }
        return result;
    }

    /** 平台攻略（UGC 笔记）检索 */
    public static List<Map<String, Object>> searchNotes(TravelNoteService noteService,
                                                        DestinationService destinationService,
                                                        String keyword, String destinationName, Integer limit) {
        Integer destinationId = resolveDestination(destinationService, destinationName);
        int size = limit == null || limit < 1 ? 3 : Math.min(limit, 10);
        IPage<TravelNote> page = noteService.pageQuery(1, size,
                Convert.toStr(keyword, ""), destinationId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (TravelNote n : page.getRecords()) {
            Map<String, Object> item = new HashMap<>();
            item.put("entity_type", "note");
            item.put("entity_id", n.getNoteId());
            item.put("title", n.getTitle());
            item.put("summary", cn.hutool.core.util.StrUtil.maxLength(
                    cn.hutool.core.util.StrUtil.nullToEmpty(n.getContent()).replaceAll("\\s+", " "), 80));
            item.put("view_count", n.getViewCount());
            item.put("like_count", n.getLikeCount());
            item.put("tags", n.getTags());
            result.add(item);
        }
        return result;
    }

    /** 平台资讯检索（节庆/公告/闭园等时效信息） */
    public static List<Map<String, Object>> searchNews(TravelNewsService newsService,
                                                       DestinationService destinationService,
                                                       String keyword, String destinationName, Integer limit) {
        Integer destinationId = resolveDestination(destinationService, destinationName);
        int size = limit == null || limit < 1 ? 3 : Math.min(limit, 10);
        IPage<TravelNews> page = newsService.pageQuery(1, size,
                Convert.toStr(keyword, ""), destinationId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (TravelNews n : page.getRecords()) {
            Map<String, Object> item = new HashMap<>();
            item.put("entity_type", "news");
            item.put("entity_id", n.getNewsId());
            item.put("title", n.getTitle());
            item.put("summary", n.getSummary());
            item.put("view_count", n.getViewCount());
            item.put("tags", n.getTags());
            result.add(item);
        }
        return result;
    }

    static Integer resolveDestination(DestinationService destinationService, String destinationName) {
        if (destinationName == null || destinationName.isBlank()) {
            return null;
        }
        return destinationService.list(new LambdaQueryWrapper<Destination>()
                        .like(Destination::getName, destinationName.trim())).stream()
                .findFirst()
                .map(Destination::getDestinationId)
                .orElse(null);
    }

    static Map<Integer, String> destNameMap(DestinationService destinationService) {
        return destinationService.list().stream()
                .collect(Collectors.toMap(Destination::getDestinationId, Destination::getName));
    }
}
