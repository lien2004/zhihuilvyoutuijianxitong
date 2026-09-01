package com.travel.controller;

import com.travel.common.Result;
import com.travel.service.AmapService;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 定位接口（免登录）：高德 IP 定位 + 浏览器精确定位逆地理
 */
@RestController
@RequestMapping("/api/location")
@RequiredArgsConstructor
public class LocationController {

    private final AmapService amapService;

    /** IP 定位（市级粗定位，无需授权） */
    @GetMapping("/ip")
    public Result<Map<String, Object>> byIp(@RequestParam(required = false) String ip) {
        // ip 不传时高德默认取请求来源 IP（经代理时由网关透传 X-Forwarded-For）
        String realIp = (ip == null || ip.isBlank()) ? "auto" : ip;
        return Result.ok(amapService.ipLocation(realIp));
    }

    /** 浏览器精确定位坐标 -> 省/市/adcode */
    @PostMapping("/regeo")
    public Result<Map<String, Object>> regeo(@RequestBody RegeoDTO dto) {
        return Result.ok(amapService.regeo(dto.lng(), dto.lat()));
    }

    public record RegeoDTO(@NotNull Double lng, @NotNull Double lat) {
    }
}
