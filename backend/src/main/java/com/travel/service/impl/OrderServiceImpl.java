package com.travel.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.common.BusinessException;
import com.travel.dto.TicketOrderDTO;
import com.travel.entity.Attraction;
import com.travel.entity.Order;
import com.travel.entity.OrderItem;
import com.travel.entity.SystemConfig;
import com.travel.mapper.OrderMapper;
import com.travel.service.AttractionService;
import com.travel.service.OrderItemService;
import com.travel.service.OrderService;
import com.travel.service.SystemConfigService;
import com.travel.vo.OrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 订单表 Service 实现（门票订单）
 * 状态：0待支付 1已支付 2已取消 3已完成
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    private final OrderItemService orderItemService;
    private final AttractionService attractionService;
    private final SystemConfigService systemConfigService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> createTicketOrder(Integer userId, TicketOrderDTO dto) {
        if (dto.getQuantity() == null || dto.getQuantity() < 1 || dto.getQuantity() > 10) {
            throw new BusinessException("购票数量须为 1-10 张");
        }
        Attraction attraction = attractionService.getById(dto.getAttractionId());
        if (attraction == null || (attraction.getStatus() != null && attraction.getStatus() == 0)) {
            throw new BusinessException("景点不存在或已下架");
        }

        Order order = new Order();
        order.setOrderNo("T" + DateUtil.format(new java.util.Date(), "yyyyMMddHHmmss") + RandomUtil.randomNumbers(3));
        order.setUserId(userId);
        BigDecimal unitPrice = attraction.getTicketPrice() == null ? BigDecimal.ZERO : attraction.getTicketPrice();
        order.setTotalAmount(unitPrice.multiply(BigDecimal.valueOf(dto.getQuantity())));
        order.setStatus(0);
        order.setExpireTime(LocalDateTime.now().plusMinutes(expireMinutes()));
        save(order);

        OrderItem item = new OrderItem();
        item.setOrderId(order.getOrderId());
        item.setItemType("ticket");
        item.setProductId(attraction.getAttractionId());
        item.setItemName(attraction.getName());
        item.setQuantity(dto.getQuantity());
        item.setUnitPrice(unitPrice);
        item.setSubtotal(order.getTotalAmount());
        orderItemService.save(item);

        return Map.of(
                "orderId", order.getOrderId(),
                "orderNo", order.getOrderNo(),
                "amount", order.getTotalAmount(),
                "expireTime", order.getExpireTime()
        );
    }

    /** 支付截止分钟数从系统配置读取，缺省 30 分钟 */
    private int expireMinutes() {
        SystemConfig config = systemConfigService.getOne(
                new LambdaQueryWrapper<SystemConfig>().eq(SystemConfig::getConfigKey, "order_expire_minutes"));
        try {
            return config == null ? 30 : Integer.parseInt(config.getConfigValue());
        } catch (NumberFormatException e) {
            return 30;
        }
    }

    @Override
    public IPage<OrderVO> myPage(Integer userId, Integer status, Integer page, Integer size) {
        IPage<Order> result = page(new Page<>(page, size),
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getUserId, userId)
                        .eq(status != null, Order::getStatus, status)
                        .orderByDesc(Order::getOrderId));
        return result.convert(this::toVO);
    }

    @Override
    public OrderVO detail(Integer userId, Integer orderId) {
        Order order = getById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException("订单不存在");
        }
        return toVO(order);
    }

    @Override
    public void pay(Integer userId, Integer orderId) {
        changeStatusSafely(orderId, userId, 0, 1);
    }

    @Override
    public void cancel(Integer userId, Integer orderId) {
        changeStatusSafely(orderId, userId, 0, 2);
    }

    /** 带前置状态检查的状态流转，避免重复支付/取消 */
    private void changeStatusSafely(Integer orderId, Integer userId, int from, int to) {
        LambdaUpdateWrapper<Order> wrapper = new LambdaUpdateWrapper<Order>()
                .eq(Order::getOrderId, orderId)
                .eq(Order::getStatus, from)
                .set(Order::getStatus, to)
                .set(to == 1, Order::getPayTime, LocalDateTime.now());
        if (userId != null) {
            wrapper.eq(Order::getUserId, userId);
        }
        boolean updated = update(wrapper);
        if (!updated) {
            throw new BusinessException("订单状态已变更，请刷新后查看");
        }
    }

    @Override
    public int expireOverdueOrders() {
        return baseMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getStatus, 0)
                .lt(Order::getExpireTime, LocalDateTime.now())
                .set(Order::getStatus, 2));
    }

    @Override
    public IPage<OrderVO> adminPage(Integer page, Integer size, String keyword, Integer status) {
        IPage<Order> result = page(new Page<>(page, size),
                new LambdaQueryWrapper<Order>()
                        .like(StrUtil.isNotBlank(keyword), Order::getOrderNo, keyword)
                        .eq(status != null, Order::getStatus, status)
                        .orderByDesc(Order::getOrderId));
        return result.convert(this::toVO);
    }

    @Override
    public void adminChangeStatus(Integer orderId, Integer status) {
        if (status == 2) {
            changeStatusSafely(orderId, null, 0, 2);
        } else if (status == 3) {
            changeStatusSafely(orderId, null, 1, 3);
        } else {
            throw new BusinessException("不支持的目标状态");
        }
    }

    /** 订单补充明细 */
    private OrderVO toVO(Order order) {
        OrderVO vo = new OrderVO();
        vo.setOrderId(order.getOrderId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setStatus(order.getStatus());
        vo.setCreateTime(order.getCreateTime());
        vo.setPayTime(order.getPayTime());
        vo.setExpireTime(order.getExpireTime());
        vo.setItems(orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, order.getOrderId())));
        return vo;
    }
}
