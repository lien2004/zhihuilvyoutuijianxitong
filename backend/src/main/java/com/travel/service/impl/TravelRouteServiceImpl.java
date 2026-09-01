package com.travel.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.Attraction;
import com.travel.entity.RouteAttraction;
import com.travel.entity.TravelRoute;
import com.travel.mapper.TravelRouteMapper;
import com.travel.service.AttractionService;
import com.travel.service.RouteAttractionService;
import com.travel.service.TravelRouteService;
import com.travel.vo.RouteDetailVO;
import com.travel.vo.RouteItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 旅游路线表 Service 实现
 */
@Service
@RequiredArgsConstructor
public class TravelRouteServiceImpl extends ServiceImpl<TravelRouteMapper, TravelRoute> implements TravelRouteService {

    private final RouteAttractionService routeAttractionService;
    private final AttractionService attractionService;

    @Override
    public IPage<TravelRoute> pageQuery(Integer page, Integer size, String keyword) {
        return page(new Page<>(page, size),
                new LambdaQueryWrapper<TravelRoute>()
                        .like(StrUtil.isNotBlank(keyword), TravelRoute::getTitle, keyword)
                        .eq(TravelRoute::getStatus, 1)
                        .orderByDesc(TravelRoute::getRouteId));
    }

    @Override
    public RouteDetailVO detailWithItems(Integer routeId) {
        TravelRoute route = getById(routeId);
        if (route == null) {
            return null;
        }
        List<RouteAttraction> relations = routeAttractionService.list(
                new LambdaQueryWrapper<RouteAttraction>()
                        .eq(RouteAttraction::getRouteId, routeId)
                        .orderByAsc(RouteAttraction::getDayNumber)
                        .orderByAsc(RouteAttraction::getVisitOrder));

        Map<Integer, Attraction> attractionMap = attractionService.list().stream()
                .collect(Collectors.toMap(Attraction::getAttractionId, a -> a, (a, b) -> a));

        RouteDetailVO vo = new RouteDetailVO();
        vo.setRoute(route);
        vo.setItems(relations.stream().map(r -> {
            RouteItemVO item = new RouteItemVO();
            item.setAttractionId(r.getAttractionId());
            Attraction attraction = attractionMap.get(r.getAttractionId());
            item.setAttractionName(attraction == null ? "未知景点" : attraction.getName());
            if (attraction != null) {
                item.setLongitude(attraction.getLongitude() == null ? null : attraction.getLongitude().doubleValue());
                item.setLatitude(attraction.getLatitude() == null ? null : attraction.getLatitude().doubleValue());
            }
            item.setDayNumber(r.getDayNumber());
            item.setVisitOrder(r.getVisitOrder());
            item.setDuration(r.getDuration());
            return item;
        }).toList());
        return vo;
    }
}
