package com.travel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.UserBehavior;
import com.travel.mapper.UserBehaviorMapper;
import com.travel.service.UserBehaviorService;
import org.springframework.stereotype.Service;

/**
 * 用户行为记录表 Service 实现
 */
@Service
public class UserBehaviorServiceImpl extends ServiceImpl<UserBehaviorMapper, UserBehavior> implements UserBehaviorService {
}
