package com.travel.agent;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Agent / LLM 配置（application.yml -> travel.agent）
 * provider 可选：openai-compatible（API Key 接入，默认）/ ollama（本地部署）
 */
@Data
@Component
@ConfigurationProperties(prefix = "travel.agent")
public class AgentProperties {

    /** 服务提供方：openai-compatible / ollama */
    private String provider = "openai-compatible";

    /** LLM 服务地址（OpenAI 兼容网关填到 /v1，Ollama 填 http://localhost:11434） */
    private String apiUrl = "https://tokendance.space/gateway/v1";

    /** API Key（openai-compatible 方式必填；本地 Ollama 留空） */
    private String apiKey = "";

    /** 模型名称 */
    private String model = "glm-4.7";

    /** 温度参数 */
    private Double temperature = 0.7;

    /** 最大生成 token 数 */
    private Integer maxTokens = 2048;
}
