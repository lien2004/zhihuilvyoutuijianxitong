package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 评价表
 */
@Data
@TableName("review")
public class Review {

    /**
     * 评价ID
     */
    @TableId(type = IdType.AUTO)
    private Integer reviewId;

    /**
     * 用户ID
     */
    private Integer userId;

    /**
     * 评价对象类型：attraction/hotel/restaurant/route
     */
    private String itemType;

    /**
     * 对象ID
     */
    private Integer itemId;

    /**
     * 评分：0.0-5.0
     */
    private BigDecimal rating;

    /**
     * 评价内容
     */
    private String content;

    /**
     * 审核状态：0待审核 1通过 2拒绝
     */
    private Integer status;

    /**
     * 评价时间
     */
    private LocalDateTime createTime;
}
