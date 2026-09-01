package com.travel.controller;

import com.travel.common.Result;
import com.travel.security.UserContext;
import com.travel.service.RecommendService;
import com.travel.vo.RecommendItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 推荐接口：GET 公开（未登录返回热门兜底），点击回写需登录
 */
@RestController
@RequestMapping("/api/recommend")
@RequiredArgsConstructor
public class RecommendController {

    private final RecommendService recommendService;

    /** 首页"为你推荐"：登录用户个性化推荐，未登录返回热门 */
    @GetMapping("/hot")
    public Result<List<RecommendItemVO>> hot(@RequestParam(defaultValue = "8") Integer limit) {
        return Result.ok(recommendService.recommendForUser(UserContext.getUserId(), limit));
    }

    /** 详情页"看了又看" */
    @GetMapping("/similar/{attractionId}")
    public Result<List<RecommendItemVO>> similar(@PathVariable Integer attractionId,
                                                 @RequestParam(defaultValue = "4") Integer limit) {
        return Result.ok(recommendService.similarAttractions(attractionId, limit));
    }

    /** 用户点击了推荐位（回写 is_clicked，用于点击率统计） */
    @PostMapping("/{recommendationId}/click")
    public Result<Void> click(@PathVariable Integer recommendationId) {
        recommendService.markClicked(UserContext.getUserId(), recommendationId);
        return Result.ok();
    }
}
