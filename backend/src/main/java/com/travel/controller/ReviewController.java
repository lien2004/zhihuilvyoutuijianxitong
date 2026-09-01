package com.travel.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.travel.common.Result;
import com.travel.dto.ReviewDTO;
import com.travel.security.UserContext;
import com.travel.service.BehaviorService;
import com.travel.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 评价接口：查询公开（GET 免登录），提交需登录
 */
@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;
    private final BehaviorService behaviorService;

    /** 某对象的已通过评价分页 */
    @GetMapping
    public Result<IPage<Map<String, Object>>> page(@RequestParam String itemType,
                                                   @RequestParam Integer itemId,
                                                   @RequestParam(defaultValue = "1") Integer page,
                                                   @RequestParam(defaultValue = "5") Integer size) {
        return Result.ok(reviewService.pageByItem(itemType, itemId, page, size));
    }

    /** 提交评价（进入待审核，管理端审核通过后展示） */
    @PostMapping
    public Result<Void> submit(@RequestBody @Valid ReviewDTO dto) {
        Integer userId = UserContext.getUserId();
        reviewService.submit(userId, dto);
        behaviorService.record(userId, dto.getItemType(), dto.getItemId(), "rate");
        return Result.ok();
    }
}
