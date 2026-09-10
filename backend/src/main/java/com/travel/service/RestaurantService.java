package com.travel.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.entity.Restaurant;
import com.travel.vo.RestaurantNearbyVO;

import java.util.List;

/**
 * 餐饮表 Service
 */
public interface RestaurantService extends IService<Restaurant> {

    /** 分页筛选查询（仅上架），sort：hot / rating / priceAsc / priceDesc */
    IPage<Restaurant> pageQuery(Integer page, Integer size, String keyword,
                                Integer destinationId, Integer categoryId, String sort);

    /** 景点附近的美食（同城、按直线距离排序） */
    List<RestaurantNearbyVO> nearbyAttraction(Integer attractionId, int limit);

    /** 酒店附近的美食（同城、按直线距离排序） */
    List<RestaurantNearbyVO> nearbyHotel(Integer hotelId, int limit);
}
