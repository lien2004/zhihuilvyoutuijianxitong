package com.travel.agent.core.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.travel.agent.config.DynamicChatClientFactory;
import com.travel.agent.core.AgentService;
import com.travel.agent.tool.SpringAiTools;
import com.travel.agent.tool.ToolCallRecorder;
import com.travel.common.BusinessException;
import com.travel.service.AgentConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Spring AI 驱动的智能体服务：
 *  - ChatClient 由 DynamicChatClientFactory 按后台 agent_config 默认智能体动态构建
 *    （多协议供应商/模型参数/系统提示词可在后台 Agent 配置中实时调整）
 *  - 会话/审计存 PostgreSQL travel_agent 库（JdbcClient）
 *  - 对话记忆由 Spring AI ChatMemory（Redis 缓存 + PG 持久化）自动管理
 *  - 工具调用由框架原生 function calling 完成（SpringAiTools @Tool）
 *  - LLM 不可用时降级为本地规则应答，保证系统可用性
 */
@Slf4j
@Service
public class SpringAiAgentService implements AgentService {

    private final DynamicChatClientFactory chatClientFactory;
    private final SpringAiTools springAiTools;
    private final ToolCallRecorder toolCallRecorder;
    private final JdbcClient aiJdbcClient;
    private final AgentConfigService agentConfigService;
    private final com.travel.service.DestinationService destinationService;
    private final com.travel.service.AttractionService attractionService;
    private final com.travel.service.HotelService hotelService;

    public SpringAiAgentService(DynamicChatClientFactory chatClientFactory,
                                SpringAiTools springAiTools,
                                ToolCallRecorder toolCallRecorder,
                                @Qualifier("aiJdbcClient") JdbcClient aiJdbcClient,
                                AgentConfigService agentConfigService,
                                com.travel.service.DestinationService destinationService,
                                com.travel.service.AttractionService attractionService,
                                com.travel.service.HotelService hotelService) {
        this.chatClientFactory = chatClientFactory;
        this.springAiTools = springAiTools;
        this.toolCallRecorder = toolCallRecorder;
        this.aiJdbcClient = aiJdbcClient;
        this.agentConfigService = agentConfigService;
        this.destinationService = destinationService;
        this.attractionService = attractionService;
        this.hotelService = hotelService;
    }

    @Override
    public ChatResult chat(Integer userId, Integer sessionId, String message) {
        long start = System.currentTimeMillis();
        // ---- 会话管理（PG） ----
        long sid;
        if (sessionId == null) {
            String title = StrUtil.maxLength(message.replace("\n", " "), 20);
            Map<String, Object> cfg = agentConfigService.snapshot();
            // 先 INSERT 再取 currval（RETURNING 经 JdbcClient query 会被驱动判为非查询语句）
            aiJdbcClient.sql("""
                            INSERT INTO chat_session(user_id, title, agent_config_snapshot, status)
                            VALUES (?, ?, ?, 1)
                            """)
                    .param(userId).param(title).param(JSONUtil.toJsonStr(cfg))
                    .update();
            sid = aiJdbcClient.sql("SELECT currval('chat_session_session_id_seq')")
                    .query(Long.class).single();
        } else {
            Integer owner = aiJdbcClient.sql("SELECT user_id FROM chat_session WHERE session_id = ?")
                    .param(sessionId).query(Integer.class).optional()
                    .orElseThrow(() -> new BusinessException("会话不存在"));
            if (!owner.equals(userId)) {
                throw new BusinessException("会话不存在");
            }
            sid = sessionId;
        }
        String conversationId = String.valueOf(sid);

        // ---- 对话：ChatClient + ChatMemory advisor + 原生工具调用 ----
        toolCallRecorder.drain(); // 清空上一轮残留
        SpringAiTools.SessionContext.bind(userId);
        String reply;
        String taskType = "qa";
        int inputTokens = 0, outputTokens = 0;
        try {
            var spec = chatClientFactory.chatClient().prompt()
                    .user(message)
                    .advisors(a -> a.param(
                            org.springframework.ai.chat.memory.ChatMemory.CONVERSATION_ID, conversationId))
                    .tools(springAiTools);
            var response = spec.call().chatResponse();
            reply = response.getResult().getOutput().getText();
            Usage usage = response.getMetadata().getUsage();
            if (usage != null) {
                inputTokens = usage.getPromptTokens() == null ? 0 : usage.getPromptTokens();
                outputTokens = usage.getCompletionTokens() == null ? 0 : usage.getCompletionTokens();
            }
        } catch (Exception e) {
            log.warn("Spring AI 对话失败，降级为本地规则应答: {}", e.getMessage());
            reply = fallbackReply(message);
        } finally {
            SpringAiTools.SessionContext.clear();
        }
        List<String> toolsUsed = toolCallRecorder.drain();
        if (toolsUsed.contains("create_itinerary")) {
            taskType = "itinerary";
        } else if (toolsUsed.contains("save_travel_guide")) {
            taskType = "guide";
        } else if (!toolsUsed.isEmpty()) {
            taskType = "search";
        }

        // ---- 审计落库（PG agent_task） ----
        long cost = System.currentTimeMillis() - start;
        try {
            aiJdbcClient.sql("""
                            INSERT INTO agent_task(user_id, session_id, task_type, input_text, output_text,
                                tools_used, input_tokens, output_tokens, status, error_message, duration)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                            """)
                    .param(userId).param(sid).param(taskType).param(message).param(reply)
                    .param(toolsUsed.isEmpty() ? null : JSONUtil.toJsonStr(toolsUsed))
                    .param(inputTokens).param(outputTokens)
                    .param(1).param((String) null).param(cost / 100.0)
                    .update();
        } catch (Exception e) {
            log.warn("agent_task 审计落库失败: {}", e.getMessage());
        }

        // ---- 更新会话时间戳 ----
        touchSession(sid);

        return new ChatResult((int) sid, reply, toolsUsed);
    }

    /**
     * 流式对话：与 chat() 流程一致，但模型增量文本通过 sink 实时回调。
     * Spring AI 原生工具调用轮次由框架内部处理，只有最终自然语言回答会流出。
     */
    @Override
    public ChatResult chatStream(Integer userId, Integer sessionId, String message,
                                 java.util.function.Consumer<String> sink) {
        long start = System.currentTimeMillis();
        long sid = ensureSession(userId, sessionId, message);
        String conversationId = String.valueOf(sid);

        toolCallRecorder.drain();
        SpringAiTools.SessionContext.bind(userId);
        StringBuilder reply = new StringBuilder();
        String taskType = "qa";
        try {
            var spec = chatClientFactory.chatClient().prompt()
                    .user(message)
                    .advisors(a -> a.param(
                            org.springframework.ai.chat.memory.ChatMemory.CONVERSATION_ID, conversationId))
                    .tools(springAiTools);
            spec.stream().chatResponse().doOnNext(cr -> {
                if (cr.getResult() == null || cr.getResult().getOutput() == null) return;
                String piece = cr.getResult().getOutput().getText();
                if (piece != null && !piece.isEmpty()) {
                    reply.append(piece);
                    sink.accept(piece);
                }
            }).blockLast();
        } catch (Exception e) {
            log.warn("Spring AI 流式对话失败: {}", e.getMessage());
            String fallback = reply.isEmpty() ? fallbackReply(message) : null;
            if (fallback != null) {
                reply.append(fallback);
                sink.accept(fallback);
            }
        } finally {
            SpringAiTools.SessionContext.clear();
        }
        List<String> toolsUsed = toolCallRecorder.drain();
        if (toolsUsed.contains("create_itinerary")) {
            taskType = "itinerary";
        } else if (toolsUsed.contains("save_travel_guide")) {
            taskType = "guide";
        } else if (!toolsUsed.isEmpty()) {
            taskType = "search";
        }
        long cost = System.currentTimeMillis() - start;
        try {
            aiJdbcClient.sql("""
                            INSERT INTO agent_task(user_id, session_id, task_type, input_text, output_text,
                                tools_used, status, error_message, duration)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                            """)
                    .param(userId).param(sid).param(taskType).param(message).param(reply.toString())
                    .param(toolsUsed.isEmpty() ? null : JSONUtil.toJsonStr(toolsUsed))
                    .param(1).param((String) null).param(cost / 100.0)
                    .update();
        } catch (Exception e) {
            log.warn("agent_task 审计落库失败: {}", e.getMessage());
        }
        touchSession(sid);
        return new ChatResult((int) sid, reply.toString(), toolsUsed);
    }

    // ==================== 会话管理（PG） ====================

    /** 查找或创建会话，返回会话ID */
    private long ensureSession(Integer userId, Integer sessionId, String message) {
        if (sessionId == null) {
            String title = StrUtil.maxLength(message.replace("\n", " "), 20);
            Map<String, Object> cfg = agentConfigService.snapshot();
            aiJdbcClient.sql("""
                            INSERT INTO chat_session(user_id, title, agent_config_snapshot, status)
                            VALUES (?, ?, ?, 1)
                            """)
                    .param(userId).param(title).param(JSONUtil.toJsonStr(cfg))
                    .update();
            return aiJdbcClient.sql("SELECT currval('chat_session_session_id_seq')")
                    .query(Long.class).single();
        }
        Integer owner = aiJdbcClient.sql("SELECT user_id FROM chat_session WHERE session_id = ?")
                .param(sessionId).query(Integer.class).optional()
                .orElseThrow(() -> new BusinessException("会话不存在"));
        if (!owner.equals(userId)) {
            throw new BusinessException("会话不存在");
        }
        return sessionId;
    }

    @Override
    public List<com.travel.vo.ChatSessionVO> mySessions(Integer userId) {
        return aiJdbcClient.sql("""
                        SELECT session_id, user_id, title, agent_config_snapshot, status, create_time, update_time
                        FROM chat_session WHERE user_id = ? ORDER BY update_time DESC
                        """)
                .param(userId)
                .query((rs, i) -> {
                    com.travel.vo.ChatSessionVO vo = new com.travel.vo.ChatSessionVO();
                    vo.setSessionId(rs.getInt("session_id"));
                    vo.setUserId(rs.getInt("user_id"));
                    vo.setTitle(rs.getString("title"));
                    vo.setAgentConfigSnapshot(rs.getString("agent_config_snapshot"));
                    vo.setStatus(rs.getInt("status"));
                    java.sql.Timestamp ct = rs.getTimestamp("create_time");
                    java.sql.Timestamp ut = rs.getTimestamp("update_time");
                    vo.setCreateTime(ct == null ? null : java.time.LocalDateTime.ofInstant(ct.toInstant(), java.time.ZoneId.systemDefault()));
                    vo.setUpdateTime(ut == null ? null : java.time.LocalDateTime.ofInstant(ut.toInstant(), java.time.ZoneId.systemDefault()));
                    return vo;
                })
                .list();
    }

    @Override
    public List<com.travel.vo.ChatMessageVO> messages(Integer userId, Integer sessionId) {
        Integer owner = aiJdbcClient.sql("SELECT user_id FROM chat_session WHERE session_id = ?")
                .param(sessionId).query(Integer.class).optional()
                .orElseThrow(() -> new BusinessException("会话不存在"));
        if (!owner.equals(userId)) {
            throw new BusinessException("会话不存在");
        }
        // 读取该会话全部记忆（滑窗外的历史也在 PG 里，全量回显给前端）
        return aiJdbcClient.sql("""
                        SELECT content, type, "timestamp" FROM spring_ai_chat_memory
                        WHERE conversation_id = ? AND type IN ('USER', 'ASSISTANT')
                        ORDER BY "timestamp" ASC
                        """)
                .param(String.valueOf(sessionId))
                .query((rs, i) -> {
                    com.travel.vo.ChatMessageVO vo = new com.travel.vo.ChatMessageVO();
                    vo.setRole(rs.getString("type").toLowerCase());
                    vo.setContent(rs.getString("content"));
                    java.sql.Timestamp ts = rs.getTimestamp("timestamp");
                    vo.setCreateTime(ts == null ? null : java.time.LocalDateTime.ofInstant(ts.toInstant(), java.time.ZoneId.systemDefault()));
                    return vo;
                })
                .list();
    }

    @Override
    public void deleteSession(Integer userId, Integer sessionId) {
        Integer owner = aiJdbcClient.sql("SELECT user_id FROM chat_session WHERE session_id = ?")
                .param(sessionId).query(Integer.class).optional()
                .orElseThrow(() -> new BusinessException("会话不存在"));
        if (!owner.equals(userId)) {
            throw new BusinessException("会话不存在");
        }
        aiJdbcClient.sql("DELETE FROM chat_session WHERE session_id = ?").param(sessionId).update();
        aiJdbcClient.sql("DELETE FROM spring_ai_chat_memory WHERE conversation_id = ?")
                .param(String.valueOf(sessionId)).update();
        aiJdbcClient.sql("UPDATE agent_task SET session_id = NULL WHERE session_id = ?").param(sessionId).update();
    }

    // ==================== 内部方法 ====================

    private void touchSession(long sessionId) {
        try {
            aiJdbcClient.sql("UPDATE chat_session SET update_time = CURRENT_TIMESTAMP WHERE session_id = ?")
                    .param(sessionId).update();
        } catch (Exception e) {
            log.warn("会话时间戳更新失败: {}", e.getMessage());
        }
    }

    /** LLM 不可用时的本地降级应答 */
    private String fallbackReply(String message) {
        if (StrUtil.containsAny(message, "酒店", "住宿", "住哪", "宾馆")) {
            return formatList("为您推荐以下酒店：", com.travel.agent.tool.ToolSearchHelpers.searchHotels(
                    hotelService, destinationService, null, null, 3));
        }
        if (StrUtil.containsAny(message, "景点", "推荐", "好玩", "去哪", "打卡")) {
            return formatList("为您推荐以下热门景点：", com.travel.agent.tool.ToolSearchHelpers.searchAttractions(
                    attractionService, destinationService, null, null, 3));
        }
        return "您好，我是智游助手 🧭（当前为离线模式，回答能力有限）：\n"
                + "1. 回复「推荐景点」获取热门景点；\n2. 回复「找酒店」获取酒店推荐；\n3. 回复「规划行程」生成专属行程。";
    }

    @SuppressWarnings("unchecked")
    private String formatList(String prefix, List<Map<String, Object>> result) {
        StringBuilder sb = new StringBuilder(prefix).append("\n");
        for (Map<String, Object> item : result) {
            sb.append("📍 ").append(item.get("name")).append("（").append(item.get("destination"))
                    .append("）：评分 ").append(item.get("rating")).append("\n");
        }
        return sb.toString().trim();
    }
}
