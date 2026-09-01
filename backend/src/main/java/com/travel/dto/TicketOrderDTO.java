package com.travel.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 门票下单参数
 */
@Data
public class TicketOrderDTO {

    @NotNull(message = "景点不能为空")
    private Integer attractionId;

    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "至少购买1张")
    @Max(value = 10, message = "单笔最多10张")
    private Integer quantity;
}
