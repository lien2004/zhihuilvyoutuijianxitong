package com.travel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 提交评价参数
 */
@Data
public class ReviewDTO {

    /** 评价对象类型：attraction/hotel/restaurant/route */
    @NotBlank(message = "对象类型不能为空")
    private String itemType;

    @NotNull(message = "对象ID不能为空")
    private Integer itemId;

    /** 评分：0.5 - 5.0 */
    @NotNull(message = "评分不能为空")
    private BigDecimal rating;

    private String content;
}
