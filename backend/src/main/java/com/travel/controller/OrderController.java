package com.travel.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.travel.common.Result;
import com.travel.dto.TicketOrderDTO;
import com.travel.security.UserContext;
import com.travel.service.OrderService;
import com.travel.vo.OrderVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 门票订单接口（需登录）
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /** 创建门票订单 */
    @PostMapping
    public Result<Map<String, Object>> create(@RequestBody @Valid TicketOrderDTO dto) {
        return Result.ok(orderService.createTicketOrder(UserContext.getUserId(), dto));
    }

    /** 我的订单分页 */
    @GetMapping("/my")
    public Result<IPage<OrderVO>> my(@RequestParam(defaultValue = "1") Integer page,
                                     @RequestParam(defaultValue = "10") Integer size,
                                     @RequestParam(required = false) Integer status) {
        return Result.ok(orderService.myPage(UserContext.getUserId(), status, page, size));
    }

    /** 订单详情 */
    @GetMapping("/{id}")
    public Result<OrderVO> detail(@PathVariable Integer id) {
        return Result.ok(orderService.detail(UserContext.getUserId(), id));
    }

    /** 模拟支付 */
    @PostMapping("/{id}/pay")
    public Result<Void> pay(@PathVariable Integer id) {
        orderService.pay(UserContext.getUserId(), id);
        return Result.ok();
    }

    /** 取消订单 */
    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Integer id) {
        orderService.cancel(UserContext.getUserId(), id);
        return Result.ok();
    }
}
