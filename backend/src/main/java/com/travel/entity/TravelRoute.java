package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 旅游路线表
 */
@Data
@TableName("travel_route")
public class TravelRoute {

    /**
     * 路线ID
     */
    @TableId(type = IdType.AUTO)
    private Integer routeId;

    /**
     * 路线标题
     */
    private String title;

    /**
     * 目的地ID
     */
    private Integer destinationId;

    /**
     * 创建用户ID
     */
    private Integer userId;

    /**
     * 路线描述
     */
    private String description;

    /**
     * 行程天数
     */
    private Integer days;

    /**
     * 预估总费用
     */
    private BigDecimal totalCost;

    /**
     * 难度：1轻松 2适中 3挑战
     */
    private Integer difficulty;

    /**
     * 版本号（Agent修改追溯）
     */
    private Integer version;

    /**
     * 状态：0草稿 1发布
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
