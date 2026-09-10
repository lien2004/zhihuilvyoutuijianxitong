package com.travel.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.travel.common.OpLog;
import com.travel.common.Result;
import com.travel.entity.SystemLog;
import com.travel.service.SystemLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理端：行为日志查询与清理（system_log 日志库）
 */
@RestController
@RequestMapping("/api/admin/logs")
@RequiredArgsConstructor
public class AdminLogController {

    private final SystemLogService systemLogService;

    /** 行为日志分页查询 */
    @GetMapping("/page")
    public Result<IPage<SystemLog>> page(@RequestParam(defaultValue = "1") Integer page,
                                         @RequestParam(defaultValue = "15") Integer size,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) String module,
                                         @RequestParam(required = false) String username,
                                         @RequestParam(required = false) Integer statusCode,
                                         @RequestParam(required = false) String startTime,
                                         @RequestParam(required = false) String endTime) {
        return Result.ok(systemLogService.pageQuery(page, size, keyword, module, username, statusCode, startTime, endTime));
    }

    /** 清理 N 天前的日志 */
    @DeleteMapping
    @OpLog(module = "操作日志", action = "清理历史日志")
    public Result<Map<String, Object>> clear(@RequestParam(defaultValue = "90") Integer days) {
        int count = systemLogService.clearBefore(days);
        return Result.ok(Map.of("cleared", count));
    }
}
