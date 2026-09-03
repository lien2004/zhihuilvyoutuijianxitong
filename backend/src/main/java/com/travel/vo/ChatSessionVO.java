package com.travel.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 会话列表项（存 PostgreSQL travel_agent.chat_session）
 */
@Data
public class ChatSessionVO {

    private Integer sessionId;

    private Integer userId;

    /** 会话标题（取首条消息前 20 字） */
    private String title;

    /** 会话创建时 Agent 配置快照（JSON） */
    private String agentConfigSnapshot;

    /** 状态：0已结束 1进行中 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
