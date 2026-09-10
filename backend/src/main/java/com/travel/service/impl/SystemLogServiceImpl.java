package com.travel.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.SystemLog;
import com.travel.mapper.SystemLogMapper;
import com.travel.service.SystemLogService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 系统行为日志 Service 实现
 */
@Service
public class SystemLogServiceImpl extends ServiceImpl<SystemLogMapper, SystemLog> implements SystemLogService {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public IPage<SystemLog> pageQuery(Integer page, Integer size, String keyword, String module,
                                      String username, Integer statusCode, String startTime, String endTime) {
        LocalDateTime begin = parse(startTime);
        LocalDateTime end = parse(endTime);
        return page(new Page<>(page == null ? 1 : page, size == null ? 15 : size),
                new LambdaQueryWrapper<SystemLog>()
                        .and(StrUtil.isNotBlank(keyword), w -> w
                                .like(SystemLog::getOperation, keyword)
                                .or().like(SystemLog::getUsername, keyword)
                                .or().like(SystemLog::getUri, keyword))
                        .eq(StrUtil.isNotBlank(module), SystemLog::getModule, module)
                        .like(StrUtil.isNotBlank(username), SystemLog::getUsername, username)
                        .eq(statusCode != null, SystemLog::getStatusCode, statusCode)
                        .ge(begin != null, SystemLog::getCreateTime, begin)
                        .le(end != null, SystemLog::getCreateTime, end)
                        .orderByDesc(SystemLog::getLogId));
    }

    @Override
    public int clearBefore(int days) {
        LocalDateTime deadline = LocalDate.now().minusDays(Math.max(days, 0)).atStartOfDay();
        return baseMapper.delete(new LambdaQueryWrapper<SystemLog>()
                .lt(SystemLog::getCreateTime, deadline));
    }

    private LocalDateTime parse(String time) {
        if (StrUtil.isBlank(time)) {
            return null;
        }
        try {
            return LocalDateTime.parse(time, DATE_TIME);
        } catch (Exception e) {
            // 兼容纯日期：2026-09-10
            try {
                return LocalDate.parse(time).atStartOfDay();
            } catch (Exception ignored) {
                return null;
            }
        }
    }
}
