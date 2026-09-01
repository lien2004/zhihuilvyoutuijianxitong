package com.travel.agent.core.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.travel.agent.AgentProperties;
import com.travel.agent.core.AgentService;
import com.travel.agent.llm.LlmClient;
import com.travel.agent.llm.LlmClient.LlmMessage;
import com.travel.agent.llm.LlmClient.LlmResponse;
import com.travel.agent.tool.ItineraryGenerator;
import com.travel.agent.tool.ToolRegistry;
import com.travel.common.BusinessException;
import com.travel.entity.AgentTask;
import com.travel.entity.ChatMessage;
import com.travel.entity.ChatSession;
import com.travel.entity.Destination;
import com.travel.entity.UserPreference;
import com.travel.mapper.UserPreferenceMapper;
import com.travel.service.AgentTaskService;
import com.travel.service.ChatMessageService;
import com.travel.service.ChatSessionService;
import com.travel.service.DestinationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Agent 调度核心（感知 -> 规划 -> 行动 -> 记忆）：
 *  1. 感知：加载会话历史与用户偏好，构建带个性化上下文的消息列表
 *  2. 规划：LLM 输出 JSON 协议（直接回答 / 调用工具）
 *  3. 行动：执行检索/行程规划等工具，把结果回传 LLM 组织最终回答（最多 3 轮）
 *  4. 记忆：会话消息、工具调用、token 用量全部落库（chat_message / agent_task）
 * LLM 不可用时自动降级为本地规则应答，保证系统可用性
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LlmAgentService implements AgentService {

    /** 工具调用最大轮数，防止死循环 */
    private static final int MAX_TOOL_ROUNDS = 3;
    /** 多轮对话携带的历史消息条数 */
    private static final int HISTORY_LIMIT = 10;

    private final ChatSessionService sessionService;
    private final ChatMessageService messageService;
    private final AgentTaskService agentTaskService;
    private final DestinationService destinationService;
    private final UserPreferenceMapper preferenceMapper;
    private final LlmClient llmClient;
    private final AgentProperties properties;
    private final ToolRegistry toolRegistry;
    private final ItineraryGenerator itineraryGenerator;

    private static final String SYSTEM_PROMPT = """
            你是"智游天下"平台的智慧旅游助手。你可以使用以下工具获取平台真实数据：

            1. search_attractions - 检索景点
               参数: {"keyword":"名称关键词，可为空","destinationName":"目的地名称如北京，可为空","limit":"数量，默认3"}
            2. search_hotels - 检索酒店
               参数: {"keyword":"名称关键词，可为空","destinationName":"目的地名称，可为空","limit":"数量，默认3"}
            3. create_itinerary - 制定多日旅游行程并保存到用户账户
               参数: {"destinationName":"目的地名称（必填）","days":"天数","preference":"用户提及的偏好如 亲子/历史/美食，可为空"}

            使用规则（必须严格遵守）：
            - 用户询问推荐、查找、对比、规划行程等需要真实数据的问题时，必须先调用工具，禁止编造景点/酒店
            - 只输出一个 JSON 对象，禁止输出任何其他文字或代码块标记：
              需要调用工具时输出: {"action":"tool","tool":"工具名","args":{...}}
              可以直接回答时输出: {"action":"answer","content":"给用户的完整回答，语气亲切，可用 emoji"}
            - 收到"工具执行结果"后，基于结果输出 {"action":"answer","content":"..."}，用清晰的结构向用户呈现
            """;

    @Override
    public ChatResult chat(Integer userId, Integer sessionId, String message) {
        long start = System.currentTimeMillis();
        // ---- 会话管理 ----
        ChatSession session;
        if (sessionId == null) {
            session = new ChatSession();
            session.setUserId(userId);
            session.setTitle(StrUtil.maxLength(message.replace("\n", " "), 20));
            session.setStatus(1);
            session.setAgentConfigSnapshot(JSONUtil.toJsonStr(Map.of(
                    "provider", properties.getProvider(),
                    "model", properties.getModel())));
            sessionService.save(session);
        } else {
            session = sessionService.getById(sessionId);
            if (session == null || !session.getUserId().equals(userId)) {
                throw new BusinessException("会话不存在");
            }
        }

        // ---- 感知：保存用户消息 + 组装上下文 ----
        ChatMessage userMsg = new ChatMessage();
        userMsg.setSessionId(session.getSessionId());
        userMsg.setRole("user");
        userMsg.setContent(message);
        messageService.save(userMsg);

        List<LlmMessage> llmMessages = new ArrayList<>();
        llmMessages.add(LlmMessage.system(SYSTEM_PROMPT + "\n当前用户偏好：" + userPreferenceSummary(userId)));
        llmMessages.addAll(loadHistory(session.getSessionId()));

        // ---- 规划 + 行动：工具调用循环 ----
        List<String> toolsUsed = new ArrayList<>();
        int inputTokens = 0, outputTokens = 0;
        String reply = null;
        String taskType = "qa";

        for (int round = 0; round < MAX_TOOL_ROUNDS; round++) {
            LlmResponse resp;
            try {
                resp = llmClient.chat(llmMessages);
            } catch (Exception e) {
                log.warn("LLM 调用失败，降级为本地规则应答: {}", e.getMessage());
                reply = fallbackReply(message);
                break;
            }
            inputTokens += resp.inputTokens() == null ? 0 : resp.inputTokens();
            outputTokens += resp.outputTokens() == null ? 0 : resp.outputTokens();

            cn.hutool.json.JSONObject action = parseAction(resp.content());
            if (action == null) {
                // 模型未遵守协议，原文返回
                reply = StrUtil.nullToDefault(resp.content(), "抱歉，我暂时无法理解该问题。");
                break;
            }
            String type = action.getStr("action");
            if ("answer".equals(type)) {
                reply = action.getStr("content", "");
                break;
            }
            if ("tool".equals(type)) {
                String tool = action.getStr("tool", "");
                cn.hutool.json.JSONObject args = action.getJSONObject("args");
                toolsUsed.add(tool);
                if ("create_itinerary".equals(tool)) {
                    taskType = "itinerary";
                } else {
                    taskType = "search";
                }
                String result;
                try {
                    Map<String, Object> safeArgs = args == null ? new HashMap<String, Object>() : args;
                    result = executeTool(userId, tool, safeArgs);
                } catch (Exception e) {
                    result = "{\"error\":\"" + StrUtil.maxLength(e.getMessage(), 120) + "\"}";
                }
                llmMessages.add(LlmMessage.assistant(resp.content()));
                llmMessages.add(LlmMessage.user("工具执行结果：" + result));
                continue;
            }
            reply = StrUtil.nullToDefault(resp.content(), "");
            break;
        }
        if (reply == null) {
            reply = "这个问题有点复杂，我先直接说说我的建议：" + fallbackReply(message);
        }

        // ---- 记忆：保存助手回复 + 任务审计 ----
        ChatMessage assistantMsg = new ChatMessage();
        assistantMsg.setSessionId(session.getSessionId());
        assistantMsg.setRole("assistant");
        assistantMsg.setContent(reply);
        if (!toolsUsed.isEmpty()) {
            assistantMsg.setToolCalls(JSONUtil.toJsonStr(toolsUsed));
            assistantMsg.setMessageMetadata(JSONUtil.toJsonStr(Map.of(
                    "inputTokens", inputTokens, "outputTokens", outputTokens,
                    "durationMs", System.currentTimeMillis() - start)));
        }
        messageService.save(assistantMsg);

        AgentTask task = new AgentTask();
        task.setUserId(userId);
        task.setSessionId(session.getSessionId());
        task.setTaskType(taskType);
        task.setInputText(message);
        task.setOutputText(reply);
        if (!toolsUsed.isEmpty()) {
            task.setToolsUsed(JSONUtil.toJsonStr(toolsUsed));
        }
        task.setInputTokens(inputTokens);
        task.setOutputTokens(outputTokens);
        task.setStatus(1);
        task.setDuration(java.math.BigDecimal.valueOf((System.currentTimeMillis() - start) / 100.0));
        agentTaskService.save(task);

        return new ChatResult(session.getSessionId(), reply, toolsUsed);
    }

    // ==================== 会话管理 ====================

    @Override
    public List<ChatSession> mySessions(Integer userId) {
        return sessionService.list(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getUserId, userId)
                .orderByDesc(ChatSession::getUpdateTime));
    }

    @Override
    public List<ChatMessage> messages(Integer userId, Integer sessionId) {
        ChatSession session = sessionService.getById(sessionId);
        if (session == null || !session.getUserId().equals(userId)) {
            throw new BusinessException("会话不存在");
        }
        return messageService.list(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, sessionId)
                .orderByAsc(ChatMessage::getMessageId));
    }

    @Override
    public void deleteSession(Integer userId, Integer sessionId) {
        ChatSession session = sessionService.getById(sessionId);
        if (session == null || !session.getUserId().equals(userId)) {
            throw new BusinessException("会话不存在");
        }
        sessionService.removeById(sessionId);
    }

    // ==================== 内部方法 ====================

    /** 加载最近的历史消息（多轮对话记忆） */
    private List<LlmMessage> loadHistory(Integer sessionId) {
        List<ChatMessage> history = messageService.list(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, sessionId)
                .orderByDesc(ChatMessage::getMessageId)
                .last("limit " + HISTORY_LIMIT));
        List<LlmMessage> messages = new ArrayList<>();
        for (int i = history.size() - 1; i >= 0; i--) {
            ChatMessage m = history.get(i);
            if ("user".equals(m.getRole()) || "assistant".equals(m.getRole())) {
                messages.add(new LlmMessage(m.getRole(), m.getContent()));
            }
        }
        return messages;
    }

    /** 执行工具：destinationName 统一转成 destinationId 后调用注册表 */
    private String executeTool(Integer userId, String tool, Map<String, Object> args) {
        Map<String, Object> params = new HashMap<>(args);
        String destName = StrUtil.toStringOrEmpty(args.get("destinationName"));
        if (StrUtil.isNotBlank(destName)) {
            Destination dest = destinationService.list(new LambdaQueryWrapper<Destination>()
                            .like(Destination::getName, destName.trim())).stream()
                    .findFirst().orElse(null);
            if (dest != null) {
                params.put("destinationId", dest.getDestinationId());
            }
        }
        return switch (tool) {
            case "search_attractions" -> JSONUtil.toJsonStr(toolRegistry.invoke("search_attractions", params));
            case "search_hotels" -> JSONUtil.toJsonStr(toolRegistry.invoke("search_hotels", params));
            case "create_itinerary" -> itineraryGenerator.generate(
                    userId,
                    destName,
                    cn.hutool.core.convert.Convert.toInt(args.get("days"), 2),
                    StrUtil.toStringOrEmpty(args.get("preference")));
            default -> "{\"error\":\"未知工具：" + tool + "\"}";
        };
    }

    /** 解析模型输出的 JSON 协议（兼容被 ```json 包裹等情况） */
    private cn.hutool.json.JSONObject parseAction(String content) {
        if (StrUtil.isBlank(content)) {
            return null;
        }
        String text = content.trim()
                .replaceAll("^```(json)?", "")
                .replaceAll("```$", "")
                .trim();
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            return null;
        }
        try {
            return JSONUtil.parseObj(text.substring(start, end + 1));
        } catch (Exception e) {
            log.warn("解析模型输出失败: {}", StrUtil.maxLength(content, 200));
            return null;
        }
    }

    /** 用户偏好摘要（拼入系统提示词，实现个性化） */
    private String userPreferenceSummary(Integer userId) {
        UserPreference pref = preferenceMapper.selectOne(
                new LambdaQueryWrapper<UserPreference>().eq(UserPreference::getUserId, userId));
        if (pref == null) {
            return "暂无（可询问用户）";
        }
        List<String> parts = new ArrayList<>();
        if (StrUtil.isNotBlank(pref.getPreferredType())) {
            parts.add("偏好类型：" + pref.getPreferredType());
        }
        if (pref.getBudgetLevel() != null) {
            parts.add("消费水平：" + switch (pref.getBudgetLevel()) {
                case 1 -> "经济";
                case 3 -> "品质";
                default -> "适中";
            });
        }
        if (StrUtil.isNotBlank(pref.getTravelStyle())) {
            parts.add("出行方式：" + pref.getTravelStyle());
        }
        if (StrUtil.isNotBlank(pref.getPreferredSeason())) {
            parts.add("偏好季节：" + pref.getPreferredSeason());
        }
        return parts.isEmpty() ? "暂无（可询问用户）" : String.join("；", parts);
    }

    /** LLM 不可用时的本地降级应答 */
    private String fallbackReply(String message) {
        if (StrUtil.containsAny(message, "酒店", "住宿", "住哪", "宾馆")) {
            return formatList("为您推荐以下酒店：", toolRegistry.invoke("search_hotels", Map.of("limit", 3)));
        }
        if (StrUtil.containsAny(message, "景点", "推荐", "好玩", "去哪", "打卡")) {
            return formatList("为您推荐以下热门景点：", toolRegistry.invoke("search_attractions", Map.of("limit", 3)));
        }
        return "您好，我是智游助手 🧭（当前为离线模式，回答能力有限）：\n"
                + "1. 回复「推荐景点」获取热门景点；\n2. 回复「找酒店」获取酒店推荐；\n3. 回复「规划行程」生成专属行程。";
    }

    @SuppressWarnings("unchecked")
    private String formatList(String prefix, Object result) {
        StringBuilder sb = new StringBuilder(prefix).append("\n");
        for (Map<String, Object> item : (List<Map<String, Object>>) result) {
            sb.append("📍 ").append(item.get("name")).append("（").append(item.get("destination"))
                    .append("）：评分 ").append(item.get("rating")).append("\n");
        }
        return sb.toString().trim();
    }
}
