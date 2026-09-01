package com.travel.agent.llm;

import java.util.List;

/**
 * 大语言模型客户端接口：屏蔽 OpenAI 兼容网关 / Ollama 的差异
 */
public interface LlmClient {

    /**
     * 发起一次多轮对话补全
     *
     * @param messages 消息列表（含 system / user / assistant）
     * @return 模型回复与 token 用量
     */
    LlmResponse chat(List<LlmMessage> messages);

    /** 检测 LLM 服务是否可用 */
    boolean available();

    /** 对话消息 */
    record LlmMessage(String role, String content) {
        public static LlmMessage system(String content) { return new LlmMessage("system", content); }
        public static LlmMessage user(String content) { return new LlmMessage("user", content); }
        public static LlmMessage assistant(String content) { return new LlmMessage("assistant", content); }
    }

    /** 模型响应：回复文本 + token 统计 */
    record LlmResponse(String content, Integer inputTokens, Integer outputTokens) {
        public static LlmResponse of(String content) {
            return new LlmResponse(content, 0, 0);
        }
    }
}
