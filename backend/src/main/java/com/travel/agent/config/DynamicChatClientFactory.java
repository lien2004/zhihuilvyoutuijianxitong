package com.travel.agent.config;

import cn.hutool.core.util.StrUtil;
import com.travel.entity.AgentConfig;
import com.travel.event.AgentConfigChangedEvent;
import com.travel.service.AgentConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.anthropic.api.AnthropicApi;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 动态智能体装配工厂：
 *  - 每次对话按后台 agent_config 的默认智能体配置构建 ChatModel / ChatClient，
 *    支持 openai（OpenAI 兼容网关，覆盖 DeepSeek/Qwen/GLM/Kimi 等）、ollama、anthropic 多协议
 *  - 模型参数（model/temperature/top_p/max_tokens）与系统提示词均取自配置
 *  - ChatClient 带平台对话记忆（Redis 缓存 + PG 持久化）
 *  - 配置变更（AgentConfigChangedEvent）自动失效缓存，下一次对话即生效
 *  - 未配置任何智能体时回退到 application.yml 自动装配的 OpenAI ChatModel + 内置提示词
 */
@Slf4j
@Component
public class DynamicChatClientFactory {

    private final AgentConfigService agentConfigService;
    private final ChatMemory chatMemory;
    /** yml 自动装配的 OpenAI ChatModel（兜底） */
    private final ObjectProvider<ChatModel> fallbackChatModel;

    public DynamicChatClientFactory(AgentConfigService agentConfigService,
                                    ChatMemory chatMemory,
                                    ObjectProvider<ChatModel> fallbackChatModel) {
        this.agentConfigService = agentConfigService;
        this.chatMemory = chatMemory;
        this.fallbackChatModel = fallbackChatModel;
    }

    private volatile String cacheKey = "";
    private volatile ChatModel cachedModel;
    private volatile ChatClient cachedClient;

    /** 当前生效的默认智能体配置（可能为 null：回退 yml） */
    public AgentConfig currentAgent() {
        return agentConfigService.getDefaultAgent();
    }

    /** 当前生效的系统提示词（配置为空时用平台内置 TravelGenius 提示词） */
    public String systemPrompt() {
        AgentConfig agent = currentAgent();
        if (agent != null && StrUtil.isNotBlank(agent.getSystemPrompt())) {
            return agent.getSystemPrompt();
        }
        return AiAgentConfig.SYSTEM_PROMPT;
    }

    /** 当前生效的 ChatModel（按协议动态构建，带缓存） */
    public synchronized ChatModel chatModel() {
        AgentConfig agent = currentAgent();
        String key = cacheKeyOf(agent);
        if (key.equals(cacheKey) && cachedModel != null) {
            return cachedModel;
        }
        ChatModel model = agent == null ? fallbackModel() : buildModel(agent);
        cacheKey = key;
        cachedModel = model;
        cachedClient = null; // 模型变了，客户端一并重建
        return model;
    }

    /** 当前生效的 ChatClient：系统提示词 + 对话记忆预置（工具由调用方按轮次挂载） */
    public synchronized ChatClient chatClient() {
        AgentConfig agent = currentAgent();
        String key = cacheKeyOf(agent);
        if (key.equals(cacheKey) && cachedClient != null) {
            return cachedClient;
        }
        ChatModel model = chatModel();
        cachedClient = ChatClient.builder(model)
                .defaultSystem(systemPrompt())
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
        cacheKey = key;
        return cachedClient;
    }

    /** 智能体配置变更：失效缓存（下一次对话按新配置构建） */
    @EventListener
    public void onAgentConfigChanged(@SuppressWarnings("unused") AgentConfigChangedEvent event) {
        synchronized (this) {
            cacheKey = "";
            cachedModel = null;
            cachedClient = null;
        }
        log.info("智能体配置已变更，动态 ChatModel/ChatClient 缓存已失效");
    }

    // ==================== 内部方法 ====================

    private String cacheKeyOf(AgentConfig agent) {
        return agent == null ? "yml-fallback"
                : agent.getConfigId() + ":" + agent.getUpdateTime() + ":" + agent.getSystemPrompt();
    }

    private ChatModel fallbackModel() {
        ChatModel model = fallbackChatModel.getIfAvailable();
        if (model == null) {
            throw new IllegalStateException("未配置智能体且 yml 兜底 ChatModel 不可用，请检查 spring.ai.openai.* 配置");
        }
        return model;
    }

    /** 按协议构建 ChatModel（多协议兼容层） */
    private ChatModel buildModel(AgentConfig agent) {
        String protocol = StrUtil.nullToEmpty(agent.getProtocol()).trim().toLowerCase();
        String baseUrl = StrUtil.blankToDefault(agent.getBaseUrl(), defaultBaseUrl(protocol));
        Double temperature = toDouble(agent.getTemperature());
        Double topP = toDouble(agent.getTopP());
        Integer maxTokens = agent.getMaxTokens() == null ? 2048 : agent.getMaxTokens();
        String model = StrUtil.nullToEmpty(agent.getModel());

        return switch (protocol) {
            case "ollama" -> OllamaChatModel.builder()
                    .ollamaApi(OllamaApi.builder().baseUrl(baseUrl).build())
                    .defaultOptions(OllamaChatOptions.builder()
                            .model(model)
                            .temperature(temperature)
                            .topP(topP)
                            .numPredict(maxTokens)
                            .build())
                    .build();
            case "anthropic" -> AnthropicChatModel.builder()
                    .anthropicApi(AnthropicApi.builder()
                            .baseUrl(baseUrl)
                            .apiKey(StrUtil.nullToEmpty(agent.getApiKey()))
                            .build())
                    .defaultOptions(AnthropicChatOptions.builder()
                            .model(model)
                            .temperature(temperature)
                            .maxTokens(maxTokens)
                            .build())
                    .build();
            default -> OpenAiChatModel.builder()
                    .openAiApi(OpenAiApi.builder()
                            .baseUrl(baseUrl)
                            .apiKey(StrUtil.nullToEmpty(agent.getApiKey()))
                            .build())
                    .defaultOptions(OpenAiChatOptions.builder()
                            .model(model)
                            .temperature(temperature)
                            .topP(topP)
                            .maxTokens(maxTokens)
                            .build())
                    .build();
        };
    }

    private String defaultBaseUrl(String protocol) {
        return switch (protocol) {
            case "ollama" -> "http://localhost:11434";
            case "anthropic" -> "https://api.anthropic.com";
            default -> "https://api.openai.com";
        };
    }

    private Double toDouble(BigDecimal value) {
        return value == null ? null : value.doubleValue();
    }
}
