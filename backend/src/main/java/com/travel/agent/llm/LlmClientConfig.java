package com.travel.agent.llm;

import com.travel.agent.AgentProperties;
import com.travel.agent.llm.impl.OllamaLlmClient;
import com.travel.agent.llm.impl.OpenAiCompatibleLlmClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * LLM 客户端装配：根据 travel.agent.provider 选择实现
 *   openai-compatible -> OpenAiCompatibleLlmClient（API Key 接入，默认）
 *   ollama            -> OllamaLlmClient（本地部署）
 */
@Configuration
public class LlmClientConfig {

    @Bean
    @ConditionalOnProperty(prefix = "travel.agent", name = "provider", havingValue = "openai-compatible")
    public LlmClient openAiCompatibleLlmClient(AgentProperties properties) {
        return new OpenAiCompatibleLlmClient(properties);
    }

    @Bean
    @ConditionalOnProperty(prefix = "travel.agent", name = "provider", havingValue = "ollama", matchIfMissing = true)
    public LlmClient ollamaLlmClient(AgentProperties properties) {
        return new OllamaLlmClient(properties);
    }
}
