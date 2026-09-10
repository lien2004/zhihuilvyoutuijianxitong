package com.travel.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.entity.AgentConfig;

import java.util.Map;

/**
 * AI 智能体配置 Service：标准智能体配置管理（多协议供应商 + 模型参数）
 */
public interface AgentConfigService extends IService<AgentConfig> {

    /** 管理端分页查询 */
    IPage<AgentConfig> pageQuery(Integer page, Integer size, String keyword, Integer status);

    /**
     * 新增 / 更新智能体配置。
     * apiKey 为空且为更新时保留原值；isDefault=1 时自动清除其他配置的默认标记
     */
    AgentConfig saveAgent(AgentConfig config);

    /** 启用 / 停用 */
    void changeStatus(Integer configId, Integer status);

    /** 设为默认智能体（全表唯一默认） */
    void setDefault(Integer configId);

    /** 删除（删除默认配置时自动提升最早的一条启用配置为默认） */
    void removeAgent(Integer configId);

    /**
     * 当前默认智能体（带内存缓存，配置变更自动失效）。
     * 无启用的默认配置时返回 null，由调用方回退到 application.yml 兜底配置
     */
    AgentConfig getDefaultAgent();

    /** 会话快照：当前生效智能体的关键信息 */
    Map<String, Object> snapshot();

    /** 探测指定配置的模型服务连通性（按协议探测对应端点） */
    Map<String, Object> testConnection(Integer configId);

    /** 探测未入库配置的连通性（表单“保存前测试”用） */
    Map<String, Object> testConnection(AgentConfig config);
}
