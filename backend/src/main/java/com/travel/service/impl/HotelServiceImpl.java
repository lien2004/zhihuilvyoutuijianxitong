package com.travel.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.Attraction;
import com.travel.entity.Category;
import com.travel.entity.Hotel;
import com.travel.mapper.HotelMapper;
import com.travel.service.AttractionService;
import com.travel.service.CategoryService;
import com.travel.service.HotelService;
import com.travel.vo.HotelNearbyVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 酒店表 Service 实现
 */
@Service
@RequiredArgsConstructor
public class HotelServiceImpl extends ServiceImpl<HotelMapper, Hotel> implements HotelService {

    private final AttractionService attractionService;
    private final CategoryService categoryService;

    @Override
    public IPage<Hotel> pageQuery(Integer page, Integer size, String keyword,
                                  Integer destinationId, Integer categoryId, String sort) {
        LambdaQueryWrapper<Hotel> wrapper = new LambdaQueryWrapper<Hotel>()
                .like(StrUtil.isNotBlank(keyword), Hotel::getName, keyword)
                .eq(destinationId != null, Hotel::getDestinationId, destinationId)
                .eq(categoryId != null, Hotel::getCategoryId, categoryId)
                .eq(Hotel::getStatus, 1);
        switch (StrUtil.blankToDefault(sort, "rating")) {
            case "priceAsc" -> wrapper.orderByAsc(Hotel::getPrice);
            case "priceDesc" -> wrapper.orderByDesc(Hotel::getPrice);
            case "hot" -> wrapper.orderByDesc(Hotel::getHotelId);
            default -> wrapper.orderByDesc(Hotel::getRating);
        }
        return page(new Page<>(page == null ? 1 : page, size == null ? 10 : size), wrapper);
    }

    @Override
    public List<HotelNearbyVO> nearbyAttraction(Integer attractionId, int limit) {
        Attraction spot = attractionService.getById(attractionId);
        if (spot == null || spot.getDestinationId() == null) {
            return List.of();
        }
        List<Hotel> hotels = list(new LambdaQueryWrapper<Hotel>()
                .eq(Hotel::getDestinationId, spot.getDestinationId())
                .eq(Hotel::getStatus, 1));
        if (hotels.isEmpty()) {
            return List.of();
        }
        // 星级名称映射一次加载
        Map<Integer, String> catNames = new HashMap<>();
        for (Category c : categoryService.lambdaQuery().eq(Category::getType, "hotel").list()) {
            catNames.put(c.getCategoryId(), c.getName());
        }
        boolean hasCoord = spot.getLongitude() != null && spot.getLatitude() != null;
        return hotels.stream()
                .map(h -> {
                    HotelNearbyVO vo = new HotelNearbyVO();
                    vo.setHotelId(h.getHotelId());
                    vo.setName(h.getName());
                    vo.setImageUrl(h.getImageUrl());
                    vo.setAddress(h.getAddress());
                    vo.setPrice(h.getPrice());
                    vo.setRating(h.getRating());
                    vo.setCategoryId(h.getCategoryId());
                    vo.setCategoryName(catNames.get(h.getCategoryId()));
                    if (hasCoord && h.getLongitude() != null && h.getLatitude() != null) {
                        vo.setDistance(haversineKm(spot.getLongitude().doubleValue(),
                                spot.getLatitude().doubleValue(),
                                h.getLongitude().doubleValue(), h.getLatitude().doubleValue()));
                    }
                    return vo;
                })
                // 有距离时按距离优先（无距离的排后面），否则按评分
                .sorted(hasCoord
                        ? Comparator.comparing(HotelNearbyVO::getDistance,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        : Comparator.comparing(HotelNearbyVO::getRating,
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
