package com.travel.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.travel.common.Result;
import com.travel.entity.TravelNote;
import com.travel.security.UserContext;
import com.travel.service.TravelNoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 旅游攻略接口：浏览免登录，发布/点赞需登录
 */
@RestController
@RequestMapping("/api/notes")
@RequiredArgsConstructor
public class NoteController {

    private final TravelNoteService travelNoteService;

    /** 攻略分页（智能搜索） */
    @GetMapping("/page")
    public Result<IPage<TravelNote>> page(@RequestParam(defaultValue = "1") Integer page,
                                          @RequestParam(defaultValue = "10") Integer size,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) Integer destinationId) {
        return Result.ok(travelNoteService.pageQuery(page, size, keyword, destinationId));
    }

    /** 攻略详情（浏览量+1） */
    @GetMapping("/{id}")
    public Result<TravelNote> detail(@PathVariable Integer id) {
        TravelNote note = travelNoteService.detailAndIncrementView(id);
        return note == null ? Result.fail("攻略不存在") : Result.ok(note);
    }

    /** 发布攻略（需登录） */
    @PostMapping
    public Result<TravelNote> publish(@RequestBody TravelNote note) {
        return Result.ok(travelNoteService.publish(UserContext.getUserId(), note));
    }

    /** 点赞 / 取消点赞（需登录，去重） */
    @PostMapping("/{id}/like")
    public Result<Map<String, Object>> like(@PathVariable Integer id) {
        return Result.ok(travelNoteService.like(UserContext.getUserId(), id));
    }
}
