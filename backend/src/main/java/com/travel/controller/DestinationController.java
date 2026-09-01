package com.travel.controller;

import com.travel.common.Result;
import com.travel.entity.Destination;
import com.travel.service.DestinationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 目的地接口（免登录）
 */
@RestController
@RequestMapping("/api/destinations")
@RequiredArgsConstructor
public class DestinationController {

    private final DestinationService destinationService;

    /** 全部目的地（前端筛选下拉框用） */
    @GetMapping("/list")
    public Result<List<Destination>> list() {
        return Result.ok(destinationService.list());
    }
}
