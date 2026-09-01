package com.travel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.ChatMessage;
import com.travel.mapper.ChatMessageMapper;
import com.travel.service.ChatMessageService;
import org.springframework.stereotype.Service;

/**
 * 对话消息表 Service 实现
 */
@Service
public class ChatMessageServiceImpl extends ServiceImpl<ChatMessageMapper, ChatMessage> implements ChatMessageService {
}
