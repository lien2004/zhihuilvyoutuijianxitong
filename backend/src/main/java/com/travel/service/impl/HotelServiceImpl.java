package com.travel.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.Hotel;
import com.travel.mapper.HotelMapper;
import com.travel.service.HotelService;
import org.springframework.stereotype.Service;

/**
 * 酒店表 Service 实现
 */
@Service
public class HotelServiceImpl extends ServiceImpl<HotelMapper, Hotel> implements HotelService {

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
}
