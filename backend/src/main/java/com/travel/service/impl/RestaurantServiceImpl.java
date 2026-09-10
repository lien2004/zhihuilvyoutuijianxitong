package com.travel.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.Attraction;
import com.travel.entity.Category;
import com.travel.entity.Hotel;
import com.travel.entity.Restaurant;
import com.travel.mapper.RestaurantMapper;
import com.travel.service.AttractionService;
import com.travel.service.CategoryService;
import com.travel.service.HotelService;
import com.travel.service.RestaurantService;
import com.travel.vo.RestaurantNearbyVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 餐饮表 Service 实现
 */
@Service
@RequiredArgsConstructor
public class RestaurantServiceImpl extends ServiceImpl<RestaurantMapper, Restaurant> implements RestaurantService {

    private final AttractionService attractionService;
    private final HotelService hotelService;
    private final CategoryService categoryService;

    @Override
    public IPage<Restaurant> pageQuery(Integer page, Integer size, String keyword,
                                       Integer destinationId, Integer categoryId, String sort) {
        LambdaQueryWrapper<Restaurant> wrapper = new LambdaQueryWrapper<Restaurant>()
                .like(StrUtil.isNotBlank(keyword), Restaurant::getName, keyword)
                .eq(destinationId != null, Restaurant::getDestinationId, destinationId)
                .eq(categoryId != null, Restaurant::getCategoryId, categoryId)
                .eq(Restaurant::getStatus, 1);
        switch (StrUtil.blankToDefault(sort, "rating")) {
            case "priceAsc" -> wrapper.orderByAsc(Restaurant::getAvgPrice);
            case "priceDesc" -> wrapper.orderByDesc(Restaurant::getAvgPrice);
            case "hot" -> wrapper.orderByDesc(Restaurant::getRestaurantId);
            default -> wrapper.orderByDesc(Restaurant::getRating);
        }
        return page(new Page<>(page == null ? 1 : page, size == null ? 10 : size), wrapper);
    }

    @Override
    public List<RestaurantNearbyVO> nearbyAttraction(Integer attractionId, int limit) {
        Attraction spot = attractionService.getById(attractionId);
        if (spot == null) {
            return List.of();
        }
        return nearby(spot.getDestinationId(), spot.getLongitude(), spot.getLatitude(), limit);
    }

    @Override
    public List<RestaurantNearbyVO> nearbyHotel(Integer hotelId, int limit) {
        Hotel hotel = hotelService.getById(hotelId);
        if (hotel == null) {
            return List.of();
        }
        return nearby(hotel.getDestinationId(), hotel.getLongitude(), hotel.getLatitude(), limit);
    }

    /** 同城美食 + haversine 距离排序（与酒店附近推荐同模式） */
    private List<RestaurantNearbyVO> nearby(Integer destinationId, BigDecimal lng, BigDecimal lat, int limit) {
        if (destinationId == null) {
            return List.of();
        }
        List<Restaurant> restaurants = list(new LambdaQueryWrapper<Restaurant>()
                .eq(Restaurant::getDestinationId, destinationId)
                .eq(Restaurant::getStatus, 1));
        if (restaurants.isEmpty()) {
            return List.of();
        }
        // 菜系名称映射一次加载
        Map<Integer, String> catNames = new HashMap<>();
        for (Category c : categoryService.lambdaQuery().eq(Category::getType, "restaurant").list()) {
            catNames.put(c.getCategoryId(), c.getName());
        }
        boolean hasCoord = lng != null && lat != null;
        return restaurants.stream()
                .map(r -> {
                    RestaurantNearbyVO vo = new RestaurantNearbyVO();
                    vo.setRestaurantId(r.getRestaurantId());
                    vo.setName(r.getName());
                    vo.setImageUrl(r.getImageUrl());
                    vo.setAddress(r.getAddress());
                    vo.setAvgPrice(r.getAvgPrice());
                    vo.setRating(r.getRating());
                    vo.setCategoryId(r.getCategoryId());
                    vo.setCategoryName(catNames.get(r.getCategoryId()));
                    if (hasCoord && r.getLongitude() != null && r.getLatitude() != null) {
                        vo.setDistance(haversineKm(lng.doubleValue(), lat.doubleValue(),
                                r.getLongitude().doubleValue(), r.getLatitude().doubleValue()));
                    }
                    return vo;
                })
                // 有距离时按距离优先（无距离的排后面），否则按评分
                .sorted(hasCoord
                        ? Comparator.comparing(RestaurantNearbyVO::getDistance,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        : Comparator.comparing(RestaurantNearbyVO::getRating,
                                Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(limit)
                .collect(Collectors.toList());
    }

    /** 球面距离（公里） */
    private double haversineKm(double lng1, double lat1, double lng2, double lat2) {
        double r = 6371.0;
        double p1 = Math.toRadians(lat1), p2 = Math.toRadians(lat2);
        double dp = Math.toRadians(lat2 - lat1), dl = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dp / 2) * Math.sin(dp / 2)
                + Math.cos(p1) * Math.cos(p2) * Math.sin(dl / 2) * Math.sin(dl / 2);
        return Math.round(r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)) * 10.0) / 10.0;
    }
}
