package com.travel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.SystemLog;
import com.travel.mapper.SystemLogMapper;
import com.travel.service.SystemLogService;
import org.springframework.stereotype.Service;

/**
 * 系统日志表 Service 实现
 */
@Service
public class SystemLogServiceImpl extends ServiceImpl<SystemLogMapper, SystemLog> implements SystemLogService {
}
