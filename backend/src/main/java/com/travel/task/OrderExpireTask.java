package com.travel.task;

import com.travel.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 订单超时自动取消任务：每 30 秒扫描一次，把超过支付截止时间仍未支付的订单置为已取消
 * travel.scheduler.enabled=false 可关闭（默认开启）
 */
@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
@ConditionalOnProperty(name = "travel.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class OrderExpireTask {

    private final OrderService orderService;

    @Scheduled(fixedDelay = 30_000, initialDelay = 10_000)
    public void cancelExpiredOrders() {
        int count = orderService.expireOverdueOrders();
        if (count > 0) {
            log.info("定时任务：已自动取消超时未支付订单 {} 笔", count);
        }
    }
}
