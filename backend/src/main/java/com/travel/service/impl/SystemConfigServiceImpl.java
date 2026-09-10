package com.travel.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.SystemConfig;
import com.travel.mapper.SystemConfigMapper;
import com.travel.service.SystemConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 系统配置 Service 实现：读写走内存缓存，配置更新后立即生效
 */
@Slf4j
@Service
public class SystemConfigServiceImpl extends ServiceImpl<SystemConfigMapper, SystemConfig> implements SystemConfigService {

    /** 配置缓存：key -> value（启动后惰性加载，更新时刷新） */
    private final ConcurrentHashMap<String, String> cache = new ConcurrentHashMap<>();

    @Override
    public List<SystemConfig> listAll() {
        return list(new LambdaQueryWrapper<SystemConfig>().orderByAsc(SystemConfig::getConfigKey));
    }

    @Override
    public void updateBatch(Map<String, String> configs) {
        if (configs == null || configs.isEmpty()) {
            return;
        }
        for (Map.Entry<String, String> entry : configs.entrySet()) {
            String key = entry.getKey();
            if (StrUtil.isBlank(key)) {
                continue;
            }
            update(new LambdaUpdateWrapper<SystemConfig>()
                    .eq(SystemConfig::getConfigKey, key)
                    .set(SystemConfig::getConfigValue, entry.getValue()));
        }
        cache.clear();
    }

    @Override
    public String getValue(String key) {
        return cache.computeIfAbsent(key, k -> {
            try {
                SystemConfig config = getOne(new LambdaQueryWrapper<SystemConfig>()
                        .eq(SystemConfig::getConfigKey, k)
                        .last("LIMIT 1"));
                // 不存在的键缓存空串，避免每次请求都打到 DB
                return config == null ? "" : StrUtil.nullToEmpty(config.getConfigValue());
            } catch (Exception e) {
                log.warn("读取系统配置 {} 失败: {}", k, e.getMessage());
                return "";
            }
        });
    }

    @Override
    public int getIntValue(String key, int def) {
        String value = getValue(key);
        if (StrUtil.isBlank(value)) {
            return def;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    @Override
    public long getLongValue(String key, long def) {
        String value = getValue(key);
        if (StrUtil.isBlank(value)) {
            return def;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    @Override
    public boolean getBoolValue(String key, boolean def) {
        String value = getValue(key);
        if (StrUtil.isBlank(value)) {
            return def;
        }
        return "true".equalsIgnoreCase(value.trim()) || "1".equals(value.trim()) || "yes".equalsIgnoreCase(value.trim());
    }
}
