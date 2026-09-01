package com.travel.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.travel.common.Result;
import com.travel.security.UserContext;
import com.travel.service.BehaviorService;
import com.travel.service.TravelRouteService;
import com.travel.vo.RouteDetailVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 旅游路线接口（浏览类接口免登录）
 */
@RestController
@RequestMapping("/api/routes")
@RequiredArgsConstructor
public class RouteController {

    private final TravelRouteService routeService;
    private final BehaviorService behaviorService;

    /** 已发布路线分页 */
    @GetMapping("/page")
    public Result<IPage<?>> page(@RequestParam(defaultValue = "1") Integer page,
                                 @RequestParam(defaultValue = "10") Integer size,
                                 @RequestParam(required = false) String keyword) {
        return Result.ok(routeService.pageQuery(page, size, keyword));
    }

    /** 路线详情（含逐日行程） */
    @GetMapping("/{id}")
    public Result<RouteDetailVO> detail(@PathVariable Integer id) {
        RouteDetailVO vo = routeService.detailWithItems(id);
        if (vo == null || vo.getRoute().getStatus() != 1) {
            return Result.fail("路线不存在或未发布");
        }
        behaviorService.record(UserContext.getUserId(), "route", id, "view");
        return Result.ok(vo);
    }
}
