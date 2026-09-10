package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 酒店表
 */
@Data
@TableName("hotel")
public class Hotel {

    /**
     * 酒店ID
     */
    @TableId(type = IdType.AUTO)
    private Integer hotelId;

    /**
     * 酒店名称
     */
    private String name;

    /**
     * 目的地ID
     */
    private Integer destinationId;

    /**
     * 分类ID（酒店星级）
     */
    private Integer categoryId;

    /**
     * 详细地址
     */
    private String address;

    /**
     * 经度（GCJ02，用于按距离查景点附近酒店）
     */
    private BigDecimal longitude;

    /**
     * 纬度（GCJ02）
     */
    private BigDecimal latitude;

    /**
     * 酒店描述
     */
    private String description;

    /**
     * 最低价格（每晚）
     */
    private BigDecimal price;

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
