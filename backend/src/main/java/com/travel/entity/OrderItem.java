package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 订单明细表
 */
@Data
@TableName("order_item")
public class OrderItem {

    /**
     * 明细ID
     */
    @TableId(type = IdType.AUTO)
    private Integer detailId;

    /**
     * 订单ID
     */
    private Integer orderId;

    /**
     * 项目类型：ticket/hotel/restaurant
     */
    private String itemType;

    /**
     * 关联项目ID（景点/酒店/餐厅）
     */
    private Integer productId;

    /**
     * 项目名称（冗余快照）
     */
    private String itemName;

    /**
     * 数量
     */
    private Integer quantity;

    /**
     * 单价
     */
    private BigDecimal unitPrice;

    /**
     * 小计
     */
    private BigDecimal subtotal;
}
