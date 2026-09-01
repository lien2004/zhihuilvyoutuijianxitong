package com.travel.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.entity.Restaurant;

/**
 * 餐饮表 Service
 */
public interface RestaurantService extends IService<Restaurant> {

    /** 分页筛选查询（仅上架），sort：hot / rating / priceAsc / priceDesc */
    IPage<Restaurant> pageQuery(Integer page, Integer size, String keyword,
                                Integer destinationId, Integer categoryId, String sort);
}
