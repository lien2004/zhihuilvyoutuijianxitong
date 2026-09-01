package com.travel.agent.tool.impl;

import cn.hutool.core.convert.Convert;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.travel.agent.tool.AgentTool;
import com.travel.entity.Destination;
import com.travel.entity.Hotel;
import com.travel.service.DestinationService;
import com.travel.service.HotelService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 工具：酒店检索
 */
@Component
@RequiredArgsConstructor
public class HotelSearchTool implements AgentTool {

    private final HotelService hotelService;
    private final DestinationService destinationService;

    @Override
    public String name() {
        return "search_hotels";
    }

    @Override
    public String description() {
        return "按关键词/目的地检索酒店，返回名称、所在地、每晚价格与评分";
    }

    @Override
    public String parameterHint() {
        return "{\"keyword\": \"关键词（可空）\", \"destinationId\": \"目的地ID（可空）\", \"limit\": \"返回条数，默认3\"}";
    }

    @Override
    public Object execute(Map<String, Object> args) {
        String keyword = Convert.toStr(args.get("keyword"), "");
        Integer destinationId = Convert.toInt(args.get("destinationId"), null);
        int limit = Convert.toInt(args.get("limit"), 3);

        IPage<Hotel> page = hotelService.pageQuery(1, limit, keyword, destinationId, null, "rating");
        Map<Integer, String> destNames = destinationService.list().stream()
                .collect(java.util.stream.Collectors.toMap(Destination::getDestinationId, Destination::getName));

        List<Map<String, Object>> result = new ArrayList<>();
        for (Hotel h : page.getRecords()) {
            Map<String, Object> item = new HashMap<>();
            item.put("hotelId", h.getHotelId());
            item.put("name", h.getName());
            item.put("destination", destNames.getOrDefault(h.getDestinationId(), "未知"));
            item.put("price", h.getPrice());
            item.put("rating", h.getRating());
            result.add(item);
        }
        return result;
    }
}
