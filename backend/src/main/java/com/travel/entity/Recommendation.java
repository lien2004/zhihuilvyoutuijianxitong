package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 推荐记录表
 */
@Data
@TableName("recommendation")
public class Recommendation {

    /**
     * 推荐ID
     */
    @TableId(type = IdType.AUTO)
    private Integer recommendationId;

    /**
     * 用户ID
     */
    private Integer userId;

    /**
     * 推荐对象类型
     */
    private String itemType;

    /**
     * 对象ID
     */
    private Integer itemId;

    /**
     * 推荐分数
     */
    private BigDecimal score;

    /**
     * 推荐理由（Agent生成）
     */
    private String reason;

    /**
     * 推荐算法：CF/CB/Hybrid/Agent
     */
    private String algorithm;

    /**
     * 用户是否点击：0否 1是
     */
    private Integer isClicked;

    /**
     * 推荐时间
     */
    private LocalDateTime createTime;
}
