package com.travel.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 智能体对话参数
 */
@Data
public class ChatDTO {

    /** 会话ID，首次对话可不传（后端自动创建会话） */
    private Integer sessionId;

    @NotBlank(message = "消息内容不能为空")
    private String message;
}
