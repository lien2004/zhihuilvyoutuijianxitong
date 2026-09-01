package com.travel.controller.admin;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.common.Result;
import com.travel.entity.Attraction;
import com.travel.service.AttractionService;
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
 * 管理端：旅游景点管理
 */
@RestController
@RequestMapping("/api/admin/attractions")
@RequiredArgsConstructor
public class AdminAttractionController {

    private final AttractionService attractionService;

    /** 分页查询（含下架数据） */
    @GetMapping("/page")
    public Result<IPage<Attraction>> page(@RequestParam(defaultValue = "1") Integer page,
                                          @RequestParam(defaultValue = "10") Integer size,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) Integer destinationId,
                                          @RequestParam(required = false) Integer categoryId,
                                          @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<Attraction> wrapper = new LambdaQueryWrapper<Attraction>()
                .like(StrUtil.isNotBlank(keyword), Attraction::getName, keyword)
                .eq(destinationId != null, Attraction::getDestinationId, destinationId)
                .eq(categoryId != null, Attraction::getCategoryId, categoryId)
                .eq(status != null, Attraction::getStatus, status)
                .orderByDesc(Attraction::getAttractionId);
        return Result.ok(attractionService.page(new Page<>(page, size), wrapper));
    }

    /** 新增 / 修改（有 id 为修改） */
    @PostMapping
    public Result<Void> save(@RequestBody Attraction attraction) {
        if (attraction.getAttractionId() == null) {
            attraction.setViewCount(0);
            attractionService.save(attraction);
        } else {
            attractionService.updateById(attraction);
        }
        return Result.ok();
    }

    /** 上架 / 下架 */
    @PutMapping("/{id}/status/{status}")
    public Result<Void> changeStatus(@PathVariable Integer id, @PathVariable Integer status) {
        Attraction attraction = new Attraction();
        attraction.setAttractionId(id);
        attraction.setStatus(status);
        attractionService.updateById(attraction);
        return Result.ok();
    }

    /** 删除 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        attractionService.removeById(id);
        return Result.ok();
    }
}
