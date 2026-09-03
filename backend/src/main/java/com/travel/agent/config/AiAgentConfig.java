package com.travel.agent.config;

import com.travel.agent.memory.RedisChatMemoryRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * Spring AI 智能体核心装配：
 *  - RedisChatMemoryRepository：Redis 缓存 + PG 持久化两级记忆仓库
 *    （内部用官方 JdbcChatMemoryRepository，数据源方言自动探测 PostgreSQL）
 *  - MessageWindowChatMemory：滑窗记忆（travel.ai.memory.window-size，默认 20 条）
 *  - ChatClient：系统提示词 + MessageChatMemoryAdvisor 预置
 */
@Configuration
@EnableConfigurationProperties(AgentProps.class)
public class AiAgentConfig {

    /** 会话内系统提示词（原生工具调用风格） */
    static final String SYSTEM_PROMPT = loadPrompt("prompts/travelgenius-system.md");;

    @Bean
    public RedisChatMemoryRepository chatMemoryRepository(StringRedisTemplate redisTemplate,
                                                          org.springframework.jdbc.core.JdbcTemplate aiJdbcTemplate,
                                                          AgentProps props) {
        return new RedisChatMemoryRepository(redisTemplate, aiJdbcTemplate, props);
    }

    @Bean
    public ChatMemory chatMemory(RedisChatMemoryRepository repository, AgentProps props) {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(repository)
                .maxMessages(props.getMemory().getWindowSize())
                .build();
    }

    @Bean
    public ChatClient chatClient(org.springframework.ai.chat.model.ChatModel chatModel,
                                 ChatMemory chatMemory) {
        return ChatClient.builder(chatModel)
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    /** 从 classpath 读取系统提示词文件 */
    private static String loadPrompt(String path) {
        try (var in = AiAgentConfig.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("加载系统提示词失败: " + path, e);
        }
    }
}