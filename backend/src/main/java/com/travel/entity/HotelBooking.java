package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 酒店预订表
 */
@Data
@TableName("hotel_booking")
public class HotelBooking {

    /**
     * 预订ID
     */
    @TableId(type = IdType.AUTO)
    private Integer bookingId;

    /**
     * 预订编号
     */
    private String bookingNo;

    /**
     * 用户ID
     */
    private Integer userId;

    /**
     * 酒店ID
     */
    private Integer hotelId;

    /**
     * 房型
     */
    private String roomType;

    /**
     * 入住日期
     */
    private LocalDate checkinDate;

    /**
     * 退房日期
     */
    private LocalDate checkoutDate;

    /**
     * 入住晚数
     */
    private Integer nights;

    /**
     * 房间数
     */
    private Integer rooms;

    /**
     * 每晚单价
     */
    private BigDecimal unitPrice;

    /**
     * 总金额
     */
    private BigDecimal totalAmount;

    /**
     * 联系人姓名
     */
    private String contactName;

    /**
     * 联系电话
     */
    private String contactPhone;

    /**
     * 预订状态：0待支付 1已确认 2已取消 3已完成
     */
    private Integer status;

    /**
     * 备注
     */
    private String remark;

    /**
     * 预订时间
     */
    private LocalDateTime createTime;

    /**
     * 支付时间
     */
    private LocalDateTime payTime;
}
