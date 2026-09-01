package com.travel.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.dto.BookingDTO;
import com.travel.entity.HotelBooking;

import java.util.Map;

/**
 * 酒店预订表 Service
 * 状态：0待支付 1已确认 2已取消 3已完成
 */
public interface HotelBookingService extends IService<HotelBooking> {

    /** 创建预订（待支付） */
    Map<String, Object> createBooking(Integer userId, BookingDTO dto);

    /** 我的预订分页（带酒店名称） */
    IPage<Map<String, Object>> myPage(Integer userId, Integer status, Integer page, Integer size);

    /** 模拟支付：0 -> 1 已确认 */
    void pay(Integer userId, Integer bookingId);

    /** 用户取消：0/1 -> 2 */
    void cancel(Integer userId, Integer bookingId);

    /** 管理端分页（带用户名/酒店名） */
    IPage<Map<String, Object>> adminPage(Integer page, Integer size, String keyword, Integer status);

    /** 管理端状态变更：0->1 确认 / 1->3 完成 / 0、1->2 取消 */
    void adminChangeStatus(Integer bookingId, Integer status);
}
