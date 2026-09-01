package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 景点表
 */
@Data
@TableName("attraction")
public class Attraction {

    /**
     * 景点ID
     */
    @TableId(type = IdType.AUTO)
    private Integer attractionId;

    /**
     * 景点名称
     */
    private String name;

    /**
     * 目的地ID
     */
    private Integer destinationId;

    /**
     * 分类ID
     */
    private Integer categoryId;

    /**
     * 景点描述
     */
    private String description;

    /**
     * 详细地址
     */
    private String address;

    /**
     * 经度
     */
    private BigDecimal longitude;

    /**
     * 纬度
     */
    private BigDecimal latitude;

    /**
     * 门票价格
     */
    private BigDecimal ticketPrice;

    /**
     * 开放时间
     */
    private String openTime;

    /**
     * 评分：0.0-5.0
     */
    private BigDecimal rating;

    /**
     * 主图URL
     */
    private String imageUrl;

    /**
     * 标签（亲子/网红/无障碍等）
     */
    private String tags;

    /**
     * 浏览次数
     */
    private Integer viewCount;

    /**
     * 状态：0下架 1上架
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 想去人数
     */
    private Integer wantCount;
}
