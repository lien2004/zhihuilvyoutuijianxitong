package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 对话会话表
 */
@Data
@TableName("chat_session")
public class ChatSession {

    /**
     * 会话ID
     */
    @TableId(type = IdType.AUTO)
    private Integer sessionId;

    /**
     * 用户ID
     */
    private Integer userId;

    /**
     * 会话标题
     */
    private String title;

    /**
     * 会话创建时Agent配置快照（JSON）
     */
    private String agentConfigSnapshot;

    /**
     * 状态：0已结束 1进行中
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
