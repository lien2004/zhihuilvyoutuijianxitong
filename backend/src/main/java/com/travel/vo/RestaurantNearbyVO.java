package com.travel.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 景点/酒店附近美食 VO（含与锚点的直线距离）
 */
@Data
public class RestaurantNearbyVO {

    private Integer restaurantId;

    private String name;

    private String imageUrl;

    private String address;

    /** 人均消费 */
    private BigDecimal avgPrice;

    /** 食客评分 */
    private BigDecimal rating;

    /** 菜系分类ID */
    private Integer categoryId;

    /** 菜系名称（中餐/西餐/日料/地方特色） */
    private String categoryName;

    /** 距锚点直线距离（公里，保留 1 位小数） */
    private Double distance;
}
