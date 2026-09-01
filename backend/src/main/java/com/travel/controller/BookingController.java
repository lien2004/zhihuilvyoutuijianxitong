package com.travel.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.travel.common.Result;
import com.travel.dto.BookingDTO;
import com.travel.security.UserContext;
import com.travel.service.HotelBookingService;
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
 * 酒店预订接口（需登录）
 */
@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final HotelBookingService bookingService;

    /** 创建预订 */
    @PostMapping
    public Result<Map<String, Object>> create(@RequestBody @Valid BookingDTO dto) {
        return Result.ok(bookingService.createBooking(UserContext.getUserId(), dto));
    }

    /** 我的预订分页 */
    @GetMapping("/my")
    public Result<IPage<Map<String, Object>>> my(@RequestParam(defaultValue = "1") Integer page,
                                                 @RequestParam(defaultValue = "10") Integer size,
                                                 @RequestParam(required = false) Integer status) {
        return Result.ok(bookingService.myPage(UserContext.getUserId(), status, page, size));
    }

    /** 模拟支付（支付后变为已确认） */
    @PostMapping("/{id}/pay")
    public Result<Void> pay(@PathVariable Integer id) {
        bookingService.pay(UserContext.getUserId(), id);
        return Result.ok();
    }

    /** 取消预订 */
    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Integer id) {
        bookingService.cancel(UserContext.getUserId(), id);
        return Result.ok();
    }
}
