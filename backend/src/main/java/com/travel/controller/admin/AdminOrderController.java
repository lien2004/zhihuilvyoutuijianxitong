package com.travel.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.travel.common.Result;
import com.travel.service.OrderService;
import com.travel.vo.OrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端：门票订单管理
 */
@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderService orderService;

    @GetMapping("/page")
    public Result<IPage<OrderVO>> page(@RequestParam(defaultValue = "1") Integer page,
                                       @RequestParam(defaultValue = "10") Integer size,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) Integer status) {
        return Result.ok(orderService.adminPage(page, size, keyword, status));
    }

    /** 状态变更：0->2 取消 / 1->3 完成 */
    @PutMapping("/{id}/status/{status}")
    public Result<Void> changeStatus(@PathVariable Integer id, @PathVariable Integer status) {
        orderService.adminChangeStatus(id, status);
        return Result.ok();
    }
}
