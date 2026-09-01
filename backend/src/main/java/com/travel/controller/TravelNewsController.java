package com.travel.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.travel.common.Result;
import com.travel.entity.TravelNews;
import com.travel.service.TravelNewsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 旅游资讯接口（浏览类接口免登录）
 */
@RestController
@RequestMapping("/api/news")
@RequiredArgsConstructor
public class TravelNewsController {

    private final TravelNewsService travelNewsService;

    /** 分页查询已发布资讯 */
    @GetMapping("/page")
    public Result<IPage<TravelNews>> page(@RequestParam(defaultValue = "1") Integer page,
                                          @RequestParam(defaultValue = "10") Integer size,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) Integer destinationId) {
        return Result.ok(travelNewsService.pageQuery(page, size, keyword, destinationId));
    }

    /** 资讯详情（浏览量 +1） */
    @GetMapping("/{id}")
    public Result<TravelNews> detail(@PathVariable Integer id) {
        TravelNews news = travelNewsService.detailAndIncrementView(id);
        return news == null ? Result.fail("资讯不存在") : Result.ok(news);
    }
}
