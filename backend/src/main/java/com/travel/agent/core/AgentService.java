package com.travel.agent.core;

import com.travel.vo.ChatMessageVO;
import com.travel.vo.ChatSessionVO;

import java.util.List;

/**
 * 智能体对话服务接口（Spring AI 驱动 + 原生工具调用 + 会话记忆）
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

    /**
     * 流式对话：模型生成的增量文本通过 sink 实时回调（SSE 推送给前端），
     * 返回值与 chat() 一致（含完整回复与会话ID）
     */
    ChatResult chatStream(Integer userId, Integer sessionId, String message,
                          java.util.function.Consumer<String> sink);

    /** 我的会话列表（按最近更新排序） */
    List<ChatSessionVO> mySessions(Integer userId);

    /** 某会话的历史消息（校验归属） */
    List<ChatMessageVO> messages(Integer userId, Integer sessionId);

    /** 删除会话（级联删除消息与记忆） */
    void deleteSession(Integer userId, Integer sessionId);

    /** 对话结果 */
    record ChatResult(Integer sessionId, String reply, List<String> toolsUsed) {
    }
}
