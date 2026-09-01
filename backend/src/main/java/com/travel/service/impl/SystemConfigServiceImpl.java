package com.travel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.SystemConfig;
import com.travel.mapper.SystemConfigMapper;
import com.travel.service.SystemConfigService;
import org.springframework.stereotype.Service;

/**
 * 系统配置表 Service 实现
 */
@Service
public class SystemConfigServiceImpl extends ServiceImpl<SystemConfigMapper, SystemConfig> implements SystemConfigService {
}
