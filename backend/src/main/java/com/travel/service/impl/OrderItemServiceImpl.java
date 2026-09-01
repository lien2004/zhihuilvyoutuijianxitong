package com.travel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.OrderItem;
import com.travel.mapper.OrderItemMapper;
import com.travel.service.OrderItemService;
import org.springframework.stereotype.Service;

/**
 * 订单明细表 Service 实现
 */
@Service
public class OrderItemServiceImpl extends ServiceImpl<OrderItemMapper, OrderItem> implements OrderItemService {
}
