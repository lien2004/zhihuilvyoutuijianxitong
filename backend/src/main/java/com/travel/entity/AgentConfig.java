package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * AI 智能体配置表（标准智能体配置管理，兼容多协议接口）
 */
@Data
@TableName("agent_config")
public class AgentConfig {

    /**
     * 配置ID
     */
    @TableId(type = IdType.AUTO)
    private Integer configId;

    /**
     * 智能体标识（英文唯一），如 travel-genius
     */
    private String agentKey;

    /**
     * 智能体名称
     */
    private String name;

    /**
     * 描述
     */
    private String description;

    /**
     * 接入协议：openai / ollama / anthropic
     */
    private String protocol;

    /**
     * 模型服务地址
     */
    private String baseUrl;

    /**
     * API Key
     */
    private String apiKey;

    /**
     * 模型名称
     */
    private String model;

    /**
     * 温度：0-2
     */
    private BigDecimal temperature;

    /**
     * 核采样：0-1
     */
    private BigDecimal topP;

    /**
     * 最大生成 token 数
     */
    private Integer maxTokens;

    /**
     * 系统提示词（空则使用平台内置 TravelGenius 提示词）
     */
    private String systemPrompt;

    /**
     * 是否默认智能体：0否 1是（全表仅一个）
     */
    private Integer isDefault;

    /**
     * 状态：0停用 1启用
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
