package com.travel.controller;

import com.travel.common.Result;
import com.travel.service.AmapService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 出行路线规划（当前位置 -> 景点），免登录
 */
@RestController
@RequestMapping("/api/route-plan")
@RequiredArgsConstructor
public class RoutePlanController {

    private final AmapService amapService;

    /** 路径规划：mode=driving/walking，坐标均为 经度,纬度 */
    @GetMapping
    public Result<Map<String, Object>> plan(@RequestParam double fromLng, @RequestParam double fromLat,
                                            @RequestParam double toLng, @RequestParam double toLat,
                                            @RequestParam(defaultValue = "driving") String mode) {
        return Result.ok(amapService.routePlan(mode, fromLng, fromLat, toLng, toLat));
    }
}
