package com.travel.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.travel.common.Result;
import com.travel.entity.UserFavorite;
import com.travel.security.UserContext;
import com.travel.service.BehaviorService;
import com.travel.service.UserFavoriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 收藏接口（需登录）
 */
@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final UserFavoriteService userFavoriteService;
    private final BehaviorService behaviorService;

    /** 收藏 / 取消收藏（切换） */
    @PostMapping("/{itemType}/{itemId}/toggle")
    public Result<Map<String, Object>> toggle(@PathVariable String itemType, @PathVariable Integer itemId) {
        Integer userId = UserContext.getUserId();
        boolean favorited = userFavoriteService.toggle(userId, itemType, itemId);
        if (favorited) {
            behaviorService.record(userId, itemType, itemId, "favorite");
        }
        return Result.ok(Map.of("favorited", favorited));
    }

    /** 查询是否已收藏 */
    @GetMapping("/status")
    public Result<Map<String, Object>> status(@RequestParam String itemType, @RequestParam Integer itemId) {
        boolean favorited = userFavoriteService.isFavorited(UserContext.getUserId(), itemType, itemId);
        return Result.ok(Map.of("favorited", favorited));
    }

    /** 我的收藏分页 */
    @GetMapping("/list")
    public Result<IPage<Map<String, Object>>> list(@RequestParam(defaultValue = "1") Integer page,
                                                   @RequestParam(defaultValue = "10") Integer size,
                                                   @RequestParam(required = false) String itemType) {
        return Result.ok(userFavoriteService.pageMy(UserContext.getUserId(), itemType, page, size));
    }
}
