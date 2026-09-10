package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 餐饮表
 */
@Data
@TableName("restaurant")
public class Restaurant {

    /**
     * 餐饮ID
     */
    @TableId(type = IdType.AUTO)
    private Integer restaurantId;

    /**
     * 餐厅名称
     */
    private String name;

    /**
     * 目的地ID
     */
    private Integer destinationId;

    /**
     * 分类ID（菜系类型）
     */
    private Integer categoryId;

    /**
     * 详细地址
     */
    private String address;

    /**
     * 经度（GCJ02，用于按距离查景点/酒店附近美食）
     */
    private BigDecimal longitude;

    /**
     * 纬度（GCJ02）
     */
    private BigDecimal latitude;

    /**
     * 餐厅描述
     */
    private String description;

    /**
     * 人均消费
     */
    private BigDecimal avgPrice;

    /**
     * 评分：0.0-5.0
     */
    private BigDecimal rating;

    /**
     * 联系电话
     */
    private String phone;

    /**
     * 图片URL
     */
    private String imageUrl;

    /**
     * 标签
     */
    private String tags;

    /**
     * 状态：0下架 1上架
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
