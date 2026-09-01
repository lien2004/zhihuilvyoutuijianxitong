package com.travel.controller.admin;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.common.Result;
import com.travel.entity.Destination;
import com.travel.service.DestinationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端：目的地管理（景点/酒店/餐饮的基础数据）
 */
@RestController
@RequestMapping("/api/admin/destinations")
@RequiredArgsConstructor
public class AdminDestinationController {

    private final DestinationService destinationService;

    @GetMapping("/page")
    public Result<IPage<Destination>> page(@RequestParam(defaultValue = "1") Integer page,
                                           @RequestParam(defaultValue = "10") Integer size,
                                           @RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<Destination> wrapper = new LambdaQueryWrapper<Destination>()
                .like(StrUtil.isNotBlank(keyword), Destination::getName, keyword)
                .orderByAsc(Destination::getDestinationId);
        return Result.ok(destinationService.page(new Page<>(page, size), wrapper));
    }

    @PostMapping
    public Result<Void> save(@RequestBody Destination destination) {
        if (destination.getDestinationId() == null) {
            destinationService.save(destination);
        } else {
            destinationService.updateById(destination);
        }
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        destinationService.removeById(id);
        return Result.ok();
    }
}
