package com.travel.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 对话历史消息（存 PostgreSQL travel_agent.spring_ai_chat_memory）
 */
@Data
public class ChatMessageVO {

    /** 消息角色：user / assistant（小写，匹配前端判断） */
    private String role;

    /** 消息内容 */
    private String content;

    /** 发送时间 */
    private LocalDateTime createTime;
}
