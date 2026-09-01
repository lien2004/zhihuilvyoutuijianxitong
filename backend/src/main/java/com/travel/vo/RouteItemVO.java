package com.travel.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 路线行程明细视图（带景点名称）
 */
@Data
public class RouteItemVO {

    private Integer attractionId;

    private String attractionName;

    /** 第几天 */
    private Integer dayNumber;

    /** 游览顺序 */
    private Integer visitOrder;

    /** 停留时长（小时） */
    private BigDecimal duration;

    /** 经度（出行路线规划用） */
    private Double longitude;

    /** 纬度 */
    private Double latitude;
}
