package com.travel.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.entity.TravelRoute;
import com.travel.vo.RouteDetailVO;

/**
 * 旅游路线表 Service
 */
public interface TravelRouteService extends IService<TravelRoute> {

    /** 已发布路线分页 */
    IPage<TravelRoute> pageQuery(Integer page, Integer size, String keyword);

    /** 路线详情（含逐日行程明细，前台/后台共用） */
    RouteDetailVO detailWithItems(Integer routeId);
}
