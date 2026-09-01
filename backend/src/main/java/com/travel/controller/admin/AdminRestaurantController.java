package com.travel.controller.admin;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.common.Result;
import com.travel.entity.Restaurant;
import com.travel.service.RestaurantService;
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
 * 管理端：餐饮信息管理
 */
@RestController
@RequestMapping("/api/admin/restaurants")
@RequiredArgsConstructor
public class AdminRestaurantController {

    private final RestaurantService restaurantService;

    @GetMapping("/page")
    public Result<IPage<Restaurant>> page(@RequestParam(defaultValue = "1") Integer page,
                                          @RequestParam(defaultValue = "10") Integer size,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) Integer destinationId,
                                          @RequestParam(required = false) Integer categoryId,
                                          @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<Restaurant> wrapper = new LambdaQueryWrapper<Restaurant>()
                .like(StrUtil.isNotBlank(keyword), Restaurant::getName, keyword)
                .eq(destinationId != null, Restaurant::getDestinationId, destinationId)
                .eq(categoryId != null, Restaurant::getCategoryId, categoryId)
                .eq(status != null, Restaurant::getStatus, status)
                .orderByDesc(Restaurant::getRestaurantId);
        return Result.ok(restaurantService.page(new Page<>(page, size), wrapper));
    }

    @PostMapping
    public Result<Void> save(@RequestBody Restaurant restaurant) {
        if (restaurant.getRestaurantId() == null) {
            restaurantService.save(restaurant);
        } else {
            restaurantService.updateById(restaurant);
        }
        return Result.ok();
    }

    @PutMapping("/{id}/status/{status}")
    public Result<Void> changeStatus(@PathVariable Integer id, @PathVariable Integer status) {
        Restaurant restaurant = new Restaurant();
        restaurant.setRestaurantId(id);
        restaurant.setStatus(status);
        restaurantService.updateById(restaurant);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        restaurantService.removeById(id);
        return Result.ok();
    }
}
