package com.travel.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 推荐结果视图
 */
@Data
public class RecommendItemVO {

    /** 推荐记录ID（点击回写用，非推荐接口返回时为空） */
    private Integer recommendationId;

    private Integer attractionId;

    private String name;

    private String destinationName;

    private String categoryName;

    private BigDecimal ticketPrice;

    private BigDecimal rating;

    private String imageUrl;

    private Integer viewCount;

    /** 综合推荐得分（0-100） */
    private Double score;

    /** 推荐理由（可解释性） */
    private String reason;

    /** 推荐算法：CB / CF / Hybrid / HOT */
    private String algorithm;
}
