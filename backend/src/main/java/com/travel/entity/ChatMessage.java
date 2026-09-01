package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 对话消息表
 */
@Data
@TableName("chat_message")
public class ChatMessage {

    /**
     * 消息ID
     */
    @TableId(type = IdType.AUTO)
    private Integer messageId;

    /**
     * 会话ID
     */
    private Integer sessionId;

    /**
     * 消息角色：user/assistant/system/tool
     */
    private String role;

    /**
     * 消息内容
     */
    private String content;

    /**
     * 工具调用记录（JSON）
     */
    private String toolCalls;

    /**
     * 元数据（引用来源/检索耗时/置信度等）
     */
    private String messageMetadata;

    /**
     * 发送时间
     */
    private LocalDateTime createTime;
}
