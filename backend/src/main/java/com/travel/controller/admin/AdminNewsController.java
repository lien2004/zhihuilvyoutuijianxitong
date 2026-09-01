package com.travel.controller.admin;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.common.Result;
import com.travel.entity.TravelNews;
import com.travel.security.UserContext;
import com.travel.service.TravelNewsService;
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
 * 管理端：旅游资讯管理
 */
@RestController
@RequestMapping("/api/admin/news")
@RequiredArgsConstructor
public class AdminNewsController {

    private final TravelNewsService travelNewsService;

    @GetMapping("/page")
    public Result<IPage<TravelNews>> page(@RequestParam(defaultValue = "1") Integer page,
                                          @RequestParam(defaultValue = "10") Integer size,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<TravelNews> wrapper = new LambdaQueryWrapper<TravelNews>()
                .like(StrUtil.isNotBlank(keyword), TravelNews::getTitle, keyword)
                .eq(status != null, TravelNews::getStatus, status)
                .orderByDesc(TravelNews::getNewsId);
        return Result.ok(travelNewsService.page(new Page<>(page, size), wrapper));
    }

    @PostMapping
    public Result<Void> save(@RequestBody TravelNews news) {
        if (news.getNewsId() == null) {
            news.setAdminId(UserContext.getUserId());
            news.setViewCount(0);
            travelNewsService.save(news);
        } else {
            travelNewsService.updateById(news);
        }
        return Result.ok();
    }

    /** 发布 / 下架 */
    @PutMapping("/{id}/status/{status}")
    public Result<Void> changeStatus(@PathVariable Integer id, @PathVariable Integer status) {
        TravelNews news = new TravelNews();
        news.setNewsId(id);
        news.setStatus(status);
        travelNewsService.updateById(news);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        travelNewsService.removeById(id);
        return Result.ok();
    }
}
