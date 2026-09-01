package com.travel.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.Restaurant;
import com.travel.mapper.RestaurantMapper;
import com.travel.service.RestaurantService;
import org.springframework.stereotype.Service;

/**
 * 餐饮表 Service 实现
 */
@Service
public class RestaurantServiceImpl extends ServiceImpl<RestaurantMapper, Restaurant> implements RestaurantService {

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
}
