package com.travel.vo;

import com.travel.entity.TravelRoute;
import lombok.Data;

import java.util.List;

/**
 * 路线详情视图：路线 + 行程明细
 */
@Data
public class RouteDetailVO {

    private TravelRoute route;

    private List<RouteItemVO> items;
}
