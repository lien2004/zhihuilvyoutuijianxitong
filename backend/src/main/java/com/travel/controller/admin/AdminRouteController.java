package com.travel.controller.admin;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.common.BusinessException;
import com.travel.common.Result;
import com.travel.dto.RouteSaveDTO;
import com.travel.entity.RouteAttraction;
import com.travel.entity.TravelRoute;
import com.travel.service.RouteAttractionService;
import com.travel.service.TravelRouteService;
import com.travel.vo.RouteDetailVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端：旅游路线管理（含每日行程明细 route_attraction）
 */
@RestController
@RequestMapping("/api/admin/routes")
@RequiredArgsConstructor
public class AdminRouteController {

    private final TravelRouteService routeService;
    private final RouteAttractionService routeAttractionService;

    @GetMapping("/page")
    public Result<IPage<TravelRoute>> page(@RequestParam(defaultValue = "1") Integer page,
                                           @RequestParam(defaultValue = "10") Integer size,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<TravelRoute> wrapper = new LambdaQueryWrapper<TravelRoute>()
                .like(StrUtil.isNotBlank(keyword), TravelRoute::getTitle, keyword)
                .eq(status != null, TravelRoute::getStatus, status)
                .orderByDesc(TravelRoute::getRouteId);
        return Result.ok(routeService.page(new Page<>(page, size), wrapper));
    }

    /** 路线详情：基本信息 + 逐日行程（带景点名称） */
    @GetMapping("/{id}")
    public Result<RouteDetailVO> detail(@PathVariable Integer id) {
        RouteDetailVO vo = routeService.detailWithItems(id);
        return vo == null ? Result.fail("路线不存在") : Result.ok(vo);
    }

    /** 新增 / 修改路线（全量替换行程明细） */
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> save(@RequestBody @Valid RouteSaveDTO dto) {
        TravelRoute route = dto.getRoute();
        if (route.getRouteId() == null) {
            route.setVersion(1);
            routeService.save(route);
        } else {
            routeService.updateById(route);
        }
        // 重建行程明细
        routeAttractionService.remove(new LambdaQueryWrapper<RouteAttraction>()
                .eq(RouteAttraction::getRouteId, route.getRouteId()));
        if (dto.getItems() != null && !dto.getItems().isEmpty()) {
            for (RouteAttraction item : dto.getItems()) {
                item.setId(null);
                item.setRouteId(route.getRouteId());
            }
            try {
                routeAttractionService.saveBatch(dto.getItems());
            } catch (DuplicateKeyException e) {
                throw new BusinessException("同一天的行程中景点重复，请检查安排");
            }
        }
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        routeService.removeById(id);
        return Result.ok();
    }
}
