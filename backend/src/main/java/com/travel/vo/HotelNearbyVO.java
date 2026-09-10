package com.travel.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 景点附近酒店 VO（含与景点的直线距离）
 */
@Data
public class HotelNearbyVO {

    private Integer hotelId;

    private String name;

    private String imageUrl;

    private String address;

    /** 参考价（每晚） */
    private BigDecimal price;

    /** 住客评分 */
    private BigDecimal rating;

    /** 星级分类ID */
    private Integer categoryId;

    /** 星级名称（五星级/四星级/三星级/民宿） */
    private String categoryName;

    /** 距景点直线距离（公里，保留 1 位小数） */
    private Double distance;
}
