package com.travel.vo;

import com.travel.entity.OrderItem;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单视图（含明细）
 */
@Data
public class OrderVO {

    private Integer orderId;

    private String orderNo;

    private Integer userId;

    private BigDecimal totalAmount;

    /** 0待支付 1已支付 2已取消 3已完成 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime payTime;

    private LocalDateTime expireTime;

    private List<OrderItem> items;
}
