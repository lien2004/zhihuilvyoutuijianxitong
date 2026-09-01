package com.travel.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.entity.Hotel;

/**
 * 酒店表 Service
 */
public interface HotelService extends IService<Hotel> {

    /** 分页筛选查询（仅上架），sort：hot / rating / priceAsc / priceDesc */
    IPage<Hotel> pageQuery(Integer page, Integer size, String keyword,
                           Integer destinationId, Integer categoryId, String sort);
}
