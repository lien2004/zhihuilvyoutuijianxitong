package com.travel.agent.core;

import com.travel.entity.ChatMessage;
import com.travel.entity.ChatSession;

import java.util.List;

/**
 * 智能体对话服务接口（LLM 驱动 + 工具调用 + 会话记忆）
 */
public interface AgentService {

    /**
     * 处理一条用户消息，返回助手回复
     *
     * @param userId    用户ID
     * @param sessionId 会话ID（为空则自动创建新会话）
     * @param message   用户输入
     */
    ChatResult chat(Integer userId, Integer sessionId, String message);

    /** 我的会话列表（按最近更新排序） */
    List<ChatSession> mySessions(Integer userId);

    /** 某会话的历史消息（校验归属） */
    List<ChatMessage> messages(Integer userId, Integer sessionId);

    /** 删除会话（级联删除消息） */
    void deleteSession(Integer userId, Integer sessionId);

    /** 对话结果 */
    record ChatResult(Integer sessionId, String reply, List<String> toolsUsed) {
    }
}
