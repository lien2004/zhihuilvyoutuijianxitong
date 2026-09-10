package com.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.travel.common.Result;
import com.travel.entity.Attraction;
import com.travel.entity.AttractionImage;
import com.travel.entity.Recommendation;
import com.travel.entity.UserBehavior;
import com.travel.security.UserContext;
import com.travel.service.AttractionImageService;
import com.travel.service.AttractionService;
import com.travel.service.BehaviorService;
import com.travel.service.RecommendationService;
import com.travel.service.UserBehaviorService;
import com.travel.service.AmapService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 景点接口（浏览类接口免登录；想去操作需登录）
 */
@RestController
@RequestMapping("/api/attractions")
@RequiredArgsConstructor
public class AttractionController {

    private final AttractionService attractionService;
    private final AttractionImageService attractionImageService;
    private final BehaviorService behaviorService;
    private final AmapService amapService;
    private final UserBehaviorService userBehaviorService;
    private final RecommendationService recommendationService;

    /** 分页查询：keyword 关键字、destinationId、categoryId、sort=hot/rating/priceAsc/priceDesc */
    @GetMapping("/page")
    public Result<IPage<Attraction>> page(@RequestParam(defaultValue = "1") Integer page,
                                          @RequestParam(defaultValue = "10") Integer size,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) Integer destinationId,
                                          @RequestParam(required = false) Integer categoryId,
                                          @RequestParam(required = false) String sort) {
        return Result.ok(attractionService.pageQuery(page, size, keyword, destinationId, categoryId, sort));
    }

    /** 热门景点（按浏览量） */
    @GetMapping("/hot")
    public Result<List<Attraction>> hot(@RequestParam(defaultValue = "8") Integer limit) {
        List<Attraction> list = attractionService.list(new LambdaQueryWrapper<Attraction>()
                .eq(Attraction::getStatus, 1)
                .orderByDesc(Attraction::getViewCount)
                .last("limit " + Math.min(Math.max(limit, 1), 20)));
        return Result.ok(list);
    }

    /**
     * 首页轮播大图：优先知名景点（按关键词白名单匹配，每个关键词取浏览量最高的代表），
     * 不足时按浏览量补齐，保证 3-5 张高质量主视觉
     */
    @GetMapping("/banner")
    public Result<List<Attraction>> banner(@RequestParam(defaultValue = "5") Integer limit) {
        List<String> famous = List.of("故宫", "西湖", "兵马俑", "泰山", "黄山", "九寨沟", "鼓浪屿",
                "布达拉宫", "八达岭", "颐和园", "武夷山", "庐山", "乌镇", "龙门石窟", "玉龙雪山", "天门山");
        List<Attraction> matched = attractionService.list(new LambdaQueryWrapper<Attraction>()
                .eq(Attraction::getStatus, 1)
                .isNotNull(Attraction::getImageUrl)
                .ne(Attraction::getImageUrl, "")
                .and(q -> {
                    for (int i = 0; i < famous.size(); i++) {
                        if (i == 0) {
                            q.like(Attraction::getName, famous.get(i));
                        } else {
                            q.or().like(Attraction::getName, famous.get(i));
                        }
                    }
                }));
        List<Attraction> result = new ArrayList<>();
        Set<Integer> chosen = new HashSet<>();
        Comparator<Attraction> byViews = Comparator.comparing(Attraction::getViewCount,
                Comparator.nullsLast(Comparator.reverseOrder()));
        for (String k : famous) {
            if (result.size() >= Math.min(limit, 5)) {
                break;
            }
            matched.stream()
                    .filter(a -> a.getName() != null && a.getName().contains(k))
                    .filter(a -> chosen.add(a.getAttractionId()))
                    .max(byViews)
                    .ifPresent(result::add);
        }
        if (result.size() < limit) {
            attractionService.list(new LambdaQueryWrapper<Attraction>()
                            .eq(Attraction::getStatus, 1)
                            .isNotNull(Attraction::getImageUrl)
                            .ne(Attraction::getImageUrl, "")
                            .orderByDesc(Attraction::getViewCount)
                            .last("limit " + Math.min(Math.max(limit, 1) * 3, 30)))
                    .forEach(a -> {
                        if (result.size() < limit && chosen.add(a.getAttractionId())) {
                            result.add(a);
                        }
                    });
        }
        return Result.ok(result);
    }

    /** 景点详情（浏览量 +1，登录用户记录浏览行为） */
    @GetMapping("/{id}")
    public Result<Attraction> detail(@PathVariable Integer id) {
        Attraction attraction = attractionService.detailAndIncrementView(id);
        if (attraction == null) {
            return Result.fail("景点不存在");
        }
        behaviorService.record(UserContext.getUserId(), "attraction", id, "view");
        return Result.ok(attraction);
    }

    /** 实时天气（按景点经纬度代理 Open-Meteo，缓存 30 分钟；无坐标返回空数据） */
    @GetMapping("/{id}/weather")
    public Result<Map<String, Object>> weather(@PathVariable Integer id) {
        Attraction attraction = attractionService.getById(id);
        if (attraction == null) {
            return Result.fail("景点不存在");
        }
        return Result.ok(amapService.currentWeather(
                attraction.getLongitude() == null ? null : attraction.getLongitude().doubleValue(),
                attraction.getLatitude() == null ? null : attraction.getLatitude().doubleValue()));
    }

    /** 详情统计：推荐次数（被推荐引擎推荐的记录数） */
    @GetMapping("/{id}/stats")
    public Result<Map<String, Object>> stats(@PathVariable Integer id) {
        Integer userId = UserContext.getUserId();
        boolean wanted = userId != null && userBehaviorService.count(new LambdaQueryWrapper<UserBehavior>()
                .eq(UserBehavior::getUserId, userId)
                .eq(UserBehavior::getItemType, "attraction")
                .eq(UserBehavior::getItemId, id)
                .eq(UserBehavior::getActionType, "want")) > 0;
        return Result.ok(Map.of(
                "recommendCount", recommendationService.count(new LambdaQueryWrapper<Recommendation>()
                        .eq(Recommendation::getItemType, "attraction")
                        .eq(Recommendation::getItemId, id)),
                "wanted", wanted,
                "wantCount", attractionService.getById(id) == null ? 0
                        : attractionService.getById(id).getWantCount() == null ? 0 : attractionService.getById(id).getWantCount()));
    }

    /** 想去 / 取消想去（登录用户，基于行为表去重） */
    @PostMapping("/{id}/want")
    public Result<Map<String, Object>> want(@PathVariable Integer id) {
        Integer userId = UserContext.getUserId();
        LambdaQueryWrapper<UserBehavior> wrapper = new LambdaQueryWrapper<UserBehavior>()
                .eq(UserBehavior::getUserId, userId)
                .eq(UserBehavior::getItemType, "attraction")
                .eq(UserBehavior::getItemId, id)
                .eq(UserBehavior::getActionType, "want");
        boolean wanted;
        if (userBehaviorService.count(wrapper) > 0) {
            userBehaviorService.remove(wrapper);
            attractionService.update(new LambdaUpdateWrapper<Attraction>()
                    .eq(Attraction::getAttractionId, id)
                    .setSql("want_count = GREATEST(want_count - 1, 0)"));
            wanted = false;
        } else {
            UserBehavior behavior = new UserBehavior();
            behavior.setUserId(userId);
            behavior.setItemType("attraction");
            behavior.setItemId(id);
            behavior.setActionType("want");
            try {
                userBehaviorService.save(behavior);
            } catch (DuplicateKeyException ignored) {
                // 并发下已存在，按已想去处理
            }
            attractionService.update(new LambdaUpdateWrapper<Attraction>()
                    .eq(Attraction::getAttractionId, id)
                    .setSql("want_count = want_count + 1"));
            wanted = true;
        }
        Attraction attraction = attractionService.getById(id);
        return Result.ok(Map.of(
                "wanted", wanted,
                "wantCount", attraction == null || attraction.getWantCount() == null ? 0 : attraction.getWantCount()));
    }

    /** 景点相册 */
    @GetMapping("/{id}/images")
    public Result<List<AttractionImage>> images(@PathVariable Integer id) {
        return Result.ok(attractionImageService.list(new LambdaQueryWrapper<AttractionImage>()
                .eq(AttractionImage::getAttractionId, id)
                .orderByAsc(AttractionImage::getSortOrder)));
    }
}
