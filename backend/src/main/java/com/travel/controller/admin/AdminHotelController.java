package com.travel.controller.admin;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.common.Result;
import com.travel.entity.Hotel;
import com.travel.service.HotelService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端：酒店信息管理
 */
@RestController
@RequestMapping("/api/admin/hotels")
@RequiredArgsConstructor
public class AdminHotelController {

    private final HotelService hotelService;

    @GetMapping("/page")
    public Result<IPage<Hotel>> page(@RequestParam(defaultValue = "1") Integer page,
                                     @RequestParam(defaultValue = "10") Integer size,
                                     @RequestParam(required = false) String keyword,
                                     @RequestParam(required = false) Integer destinationId,
                                     @RequestParam(required = false) Integer categoryId,
                                     @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<Hotel> wrapper = new LambdaQueryWrapper<Hotel>()
                .like(StrUtil.isNotBlank(keyword), Hotel::getName, keyword)
                .eq(destinationId != null, Hotel::getDestinationId, destinationId)
                .eq(categoryId != null, Hotel::getCategoryId, categoryId)
                .eq(status != null, Hotel::getStatus, status)
                .orderByDesc(Hotel::getHotelId);
        return Result.ok(hotelService.page(new Page<>(page, size), wrapper));
    }

    @PostMapping
    public Result<Void> save(@RequestBody Hotel hotel) {
        if (hotel.getHotelId() == null) {
            hotelService.save(hotel);
        } else {
            hotelService.updateById(hotel);
        }
        return Result.ok();
    }

    @PutMapping("/{id}/status/{status}")
    public Result<Void> changeStatus(@PathVariable Integer id, @PathVariable Integer status) {
        Hotel hotel = new Hotel();
        hotel.setHotelId(id);
        hotel.setStatus(status);
        hotelService.updateById(hotel);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        hotelService.removeById(id);
        return Result.ok();
    }
}
