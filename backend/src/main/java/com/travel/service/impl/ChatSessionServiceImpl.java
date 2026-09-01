package com.travel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.ChatSession;
import com.travel.mapper.ChatSessionMapper;
import com.travel.service.ChatSessionService;
import org.springframework.stereotype.Service;

/**
 * 对话会话表 Service 实现
 */
@Service
public class ChatSessionServiceImpl extends ServiceImpl<ChatSessionMapper, ChatSession> implements ChatSessionService {
}
