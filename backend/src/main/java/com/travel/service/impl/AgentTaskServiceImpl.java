package com.travel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.AgentTask;
import com.travel.mapper.AgentTaskMapper;
import com.travel.service.AgentTaskService;
import org.springframework.stereotype.Service;

/**
 * 智能体任务表 Service 实现
 */
@Service
public class AgentTaskServiceImpl extends ServiceImpl<AgentTaskMapper, AgentTask> implements AgentTaskService {
}
