package com.travel.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.entity.SystemConfig;

import java.util.List;
import java.util.Map;

/**
 * 系统配置 Service（system_config 表，带内存缓存）
 */
public interface SystemConfigService extends IService<SystemConfig> {

    /** 全量配置（按配置键排序） */
    List<SystemConfig> listAll();

    /**
     * 批量更新配置值（只更新已存在的键，未知键忽略）。
     * 更新成功后自动刷新内存缓存
     */
    void updateBatch(Map<String, String> configs);

    /**
     * 读取配置值（带内存缓存；库中不存在或 DB 异常时返回 null）
     */
    String getValue(String key);

    /** 读取整型配置，缺省返回 def */
    int getIntValue(String key, int def);

    /** 读取长整型配置，缺省返回 def */
    long getLongValue(String key, long def);

    /** 读取布尔配置（true/1/yes 视为真），缺省返回 def */
    boolean getBoolValue(String key, boolean def);
}
