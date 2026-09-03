package com.travel.agent.memory;

import com.travel.agent.config.AgentProps;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Redis + PostgreSQL 两级对话记忆仓库（实现 Spring AI ChatMemoryRepository）。
 *  读：先查 Redis 缓存，未命中回源 PG 并写回缓存（TTL 见 travel.ai.memory.redis-ttl-days）
 *  写：write-through —— 同时写 Redis 与 PG，保证缓存与持久层一致
 *  仅持久化 USER/ASSISTANT/SYSTEM 三类消息，TOOL 消息过滤（与官方 JdbcChatMemoryRepository 行为一致）
 */
@Slf4j
public class RedisChatMemoryRepository implements ChatMemoryRepository {

    private final StringRedisTemplate redisTemplate;
    private final ChatMemoryRepository jdbcDelegate;
    private final AgentProps props;

    public RedisChatMemoryRepository(StringRedisTemplate redisTemplate,
                                     org.springframework.jdbc.core.JdbcTemplate aiJdbcTemplate,
                                     AgentProps props) {
        this.redisTemplate = redisTemplate;
        // 官方 JDBC 仓库做持久层，PostgreSQL 方言自动探测
        this.jdbcDelegate = org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository.builder()
                .jdbcTemplate(aiJdbcTemplate)
                .build();
        this.props = props;
    }

    @Override
    public List<String> findConversationIds() {
        return jdbcDelegate.findConversationIds();
    }

    @Override
    public List<Message> findByConversationId(String conversationId) {
        // 1. 查缓存
        try {
            List<String> cached = redisTemplate.opsForList().range(key(conversationId), 0, -1);
            if (cached != null && !cached.isEmpty()) {
                return deserialize(cached);
            }
        } catch (Exception e) {
            log.warn("读取 Redis 记忆缓存失败，回源 PG: {}", e.getMessage());
        }
        // 2. 回源 PG 并写回缓存
        List<Message> messages = jdbcDelegate.findByConversationId(conversationId);
        cacheMessages(conversationId, messages);
        return messages;
    }

    @Override
    public void saveAll(String conversationId, List<Message> messages) {
        // 持久层为全量覆盖写
        jdbcDelegate.saveAll(conversationId, messages);
        cacheMessages(conversationId, messages);
    }

    @Override
    public void deleteByConversationId(String conversationId) {
        jdbcDelegate.deleteByConversationId(conversationId);
        redisTemplate.delete(key(conversationId));
    }

    // ==================== 内部方法 ====================

    private String key(String conversationId) {
        return props.getRedisKeyPrefix() + conversationId;
    }

    private void cacheMessages(String conversationId, List<Message> messages) {
        try {
            String key = key(conversationId);
            redisTemplate.delete(key);
            for (Message m : messages) {
                if (m.getMessageType() == MessageType.TOOL) {
                    continue;
                }
                redisTemplate.opsForList().rightPush(key, serialize(m));
            }
            if (!messages.isEmpty()) {
                redisTemplate.expire(key, Duration.ofDays(props.getMemory().getRedisTtlDays()));
            }
        } catch (Exception e) {
            // 缓存写失败不影响主流程（PG 已落库）
            log.warn("写入 Redis 记忆缓存失败: {}", e.getMessage());
        }
    }

    /** 消息序列化：type|content，文本内容不含竖线（LLM 文本场景足够） */
    private String serialize(Message m) {
        return m.getMessageType().name() + "|" + m.getText();
    }

    private List<Message> deserialize(List<String> raw) {
        List<Message> messages = new ArrayList<>();
        for (String s : raw) {
            int idx = s.indexOf('|');
            if (idx <= 0) {
                continue;
            }
            String type = s.substring(0, idx);
            String content = s.substring(idx + 1);
            Message m = buildMessage(type, content);
            if (m != null) {
                messages.add(m);
            }
        }
        return messages;
    }

    private Message buildMessage(String type, String content) {
        MessageType mt;
        try {
            mt = MessageType.valueOf(type);
        } catch (IllegalArgumentException e) {
            return null;
        }
        return switch (mt) {
            case USER -> new UserMessage(content);
            case ASSISTANT -> new AssistantMessage(content);
            case SYSTEM -> new SystemMessage(content);
            default -> null;
        };
    }

    /** 供测试/运维检查：会话是否已缓存 */
    public boolean isCached(String conversationId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key(conversationId)));
    }
}
