package com.travel.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.dto.TicketOrderDTO;
import com.travel.entity.Order;
import com.travel.vo.OrderVO;

import java.util.Map;

/**
 * 订单表 Service（门票订单）
 */
public interface OrderService extends IService<Order> {

    /** 创建门票订单（待支付，含支付截止时间） */
    Map<String, Object> createTicketOrder(Integer userId, TicketOrderDTO dto);

    /** 我的订单分页（带明细） */
    IPage<OrderVO> myPage(Integer userId, Integer status, Integer page, Integer size);

    /** 订单详情（校验归属，带明细） */
    OrderVO detail(Integer userId, Integer orderId);

    /** 模拟支付：0待支付 -> 1已支付 */
    void pay(Integer userId, Integer orderId);

    /** 用户取消：0待支付 -> 2已取消 */
    void cancel(Integer userId, Integer orderId);

    /** 关闭超时未支付订单（定时任务调用），返回关闭数量 */
    int expireOverdueOrders();

    /** 管理端订单分页 */
    IPage<OrderVO> adminPage(Integer page, Integer size, String keyword, Integer status);

    /** 管理端状态变更：0->2 取消 / 1->3 完成 */
    void adminChangeStatus(Integer orderId, Integer status);
}
