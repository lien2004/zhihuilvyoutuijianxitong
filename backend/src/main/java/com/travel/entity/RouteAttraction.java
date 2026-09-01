package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 路线景点关联表
 */
@Data
@TableName("route_attraction")
public class RouteAttraction {

    /**
     * 关联ID
     */
    private Integer id;

    /**
     * 路线ID
     */
    private Integer routeId;

    /**
     * 景点ID
     */
    private Integer attractionId;

    /**
     * 游览顺序
     */
    private Integer visitOrder;

    /**
     * 第几天
     */
    private Integer dayNumber;

    /**
     * 停留时长（小时）
     */
    private BigDecimal duration;
}
