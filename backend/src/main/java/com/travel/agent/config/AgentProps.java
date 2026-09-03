package com.travel.agent.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI 智能体自定义配置（travel.ai.* 前缀）
 */
@Data
@ConfigurationProperties(prefix = "travel.ai")
public class AgentProps {

    private final Memory memory = new Memory();

    /** Redis 记忆缓存键前缀 */
    private String redisKeyPrefix = "travel:ai:memory:";

    @Data
    public static class Memory {
        /** 对话记忆滑窗大小（条） */
        private int windowSize = 20;
        /** Redis 缓存 TTL（天） */
        private int redisTtlDays = 7;
    }
}
