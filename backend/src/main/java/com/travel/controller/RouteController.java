package com.travel.controller;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.travel.agent.tool.LlmItineraryPlanner;
import com.travel.common.BusinessException;
import com.travel.common.Result;
import com.travel.security.UserContext;
import com.travel.service.BehaviorService;
import com.travel.service.TravelRouteService;
import com.travel.vo.RouteDetailVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 旅游路线接口（浏览类接口免登录）
 */
@RestController
@RequestMapping("/api/routes")
@RequiredArgsConstructor
public class RouteController {

    private final TravelRouteService routeService;
    private final BehaviorService behaviorService;
    private final LlmItineraryPlanner llmItineraryPlanner;

    /** 已发布路线分页 */
    @GetMapping("/page")
    public Result<IPage<?>> page(@RequestParam(defaultValue = "1") Integer page,
                                 @RequestParam(defaultValue = "10") Integer size,
                                 @RequestParam(required = false) String keyword) {
        return Result.ok(routeService.pageQuery(page, size, keyword));
    }

    /**
     * AI 一键生成路线：直接调用行程生成器，确定性落库（travel_route + route_attraction，status=1 已发布），
     * 返回新路线 ID 供前端刷新列表 / 跳转详情。
     * 由大模型从平台真实候选景点中深度规划（选点+每日编排+主题文案），失败自动回退规则版，保证必落库。
     */
    @PostMapping("/ai-generate")
    public Result<Map<String, Object>> aiGenerate(@RequestParam String destination,
                                                  @RequestParam(defaultValue = "2") Integer days,
                                                  @RequestParam(required = false) String preference) {
        Integer userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException("请先登录后再生成路线");
        }
        String json = llmItineraryPlanner.planAndSave(userId, destination,
                days == null ? 2 : days, preference == null ? "" : preference);
        JSONObject obj = JSONUtil.parseObj(json);
        if (!obj.getBool("success", false)) {
            return Result.fail(obj.getStr("error", "生成失败，请换个目的地重试"));
        }
        Map<String, Object> data = new HashMap<>();
        data.put("routeId", obj.getInt("routeId"));
        data.put("title", obj.getStr("title"));
        data.put("days", obj.getInt("days"));
        return Result.ok(data);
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
