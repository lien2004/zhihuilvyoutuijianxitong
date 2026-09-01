package com.travel.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.travel.common.Result;
import com.travel.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理端：评价审核
 */
@RestController
@RequestMapping("/api/admin/reviews")
@RequiredArgsConstructor
public class AdminReviewController {

    private final ReviewService reviewService;

    /** 分页（status：0待审核 1通过 2拒绝） */
    @GetMapping("/page")
    public Result<IPage<Map<String, Object>>> page(@RequestParam(defaultValue = "1") Integer page,
                                                   @RequestParam(defaultValue = "10") Integer size,
                                                   @RequestParam(required = false) String itemType,
                                                   @RequestParam(required = false) Integer status) {
        return Result.ok(reviewService.adminPage(page, size, itemType, status));
    }

    /** 审核状态变更：1通过 2拒绝 */
    @PutMapping("/{id}/status/{status}")
    public Result<Void> changeStatus(@PathVariable Integer id, @PathVariable Integer status) {
        reviewService.update()
                .set("status", status)
                .eq("review_id", id)
                .update();
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        reviewService.removeById(id);
        return Result.ok();
    }
}
