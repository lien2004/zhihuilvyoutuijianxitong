package com.travel.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.travel.common.Result;
import com.travel.entity.Restaurant;
import com.travel.security.UserContext;
import com.travel.service.BehaviorService;
import com.travel.service.RestaurantService;
import com.travel.vo.RestaurantNearbyVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 餐饮接口（浏览类接口免登录）
 */
@RestController
@RequestMapping("/api/restaurants")
@RequiredArgsConstructor
public class RestaurantController {

    private final RestaurantService restaurantService;
    private final BehaviorService behaviorService;

    /** 分页查询：keyword、destinationId、categoryId（菜系）、sort=rating/priceAsc/priceDesc */
    @GetMapping("/page")
    public Result<IPage<Restaurant>> page(@RequestParam(defaultValue = "1") Integer page,
                                          @RequestParam(defaultValue = "10") Integer size,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) Integer destinationId,
                                          @RequestParam(required = false) Integer categoryId,
                                          @RequestParam(required = false) String sort) {
        return Result.ok(restaurantService.pageQuery(page, size, keyword, destinationId, categoryId, sort));
    }

    /** 景点附近的美食（同城、按直线距离排序，含人均与菜系） */
    @GetMapping("/nearby")
    public Result<List<RestaurantNearbyVO>> nearby(@RequestParam Integer attractionId,
                                                   @RequestParam(defaultValue = "6") Integer limit) {
        return Result.ok(restaurantService.nearbyAttraction(attractionId, limit == null ? 6 : limit));
    }

    /** 酒店附近的美食（同城、按直线距离排序） */
    @GetMapping("/nearby-hotel")
    public Result<List<RestaurantNearbyVO>> nearbyHotel(@RequestParam Integer hotelId,
                                                        @RequestParam(defaultValue = "6") Integer limit) {
        return Result.ok(restaurantService.nearbyHotel(hotelId, limit == null ? 6 : limit));
    }

    /** 餐厅详情（登录用户记录浏览行为） */
    @GetMapping("/{id}")
    public Result<Restaurant> detail(@PathVariable Integer id) {
        Restaurant restaurant = restaurantService.getById(id);
        if (restaurant != null) {
            behaviorService.record(UserContext.getUserId(), "restaurant", id, "view");
        }
        return Result.ok(restaurant);
    }
}
