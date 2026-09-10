package com.travel.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.entity.Hotel;
import com.travel.vo.HotelNearbyVO;

import java.util.List;

/**
 * 酒店表 Service
 */
public interface HotelService extends IService<Hotel> {

    /** 分页筛选查询（仅上架），sort：hot / rating / priceAsc / priceDesc */
    IPage<Hotel> pageQuery(Integer page, Integer size, String keyword,
                           Integer destinationId, Integer categoryId, String sort);

    /** 景点附近的酒店：同城上架酒店，有坐标时按直线距离排序，否则按评分 */
    List<HotelNearbyVO> nearbyAttraction(Integer attractionId, int limit);
}
