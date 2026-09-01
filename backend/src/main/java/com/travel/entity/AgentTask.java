package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 智能体任务表
 */
@Data
@TableName("agent_task")
public class AgentTask {

    /**
     * 任务ID
     */
    @TableId(type = IdType.AUTO)
    private Integer taskId;

    /**
     * 用户ID
     */
    private Integer userId;

    /**
     * 会话ID
     */
    private Integer sessionId;

    /**
     * 任务类型：recommendation/itinerary/search/qa
     */
    private String taskType;

    /**
     * 输入内容
     */
    private String inputText;

    /**
     * 输出内容
     */
    private String outputText;

    /**
     * 使用的工具列表（JSON数组）
     */
    private String toolsUsed;

    /**
     * 输入token数
     */
    private Integer inputTokens;

    /**
     * 输出token数
     */
    private Integer outputTokens;

    /**
     * 状态：0执行中 1成功 2失败
     */
    private Integer status;

    /**
     * 失败原因
     */
    private String errorMsg;

    /**
     * 耗时（秒）
     */
    private BigDecimal duration;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
