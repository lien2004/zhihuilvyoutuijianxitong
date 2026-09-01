package com.travel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.UserPreference;
import com.travel.mapper.UserPreferenceMapper;
import com.travel.service.UserPreferenceService;
import org.springframework.stereotype.Service;

/**
 * 用户偏好表 Service 实现
 */
@Service
public class UserPreferenceServiceImpl extends ServiceImpl<UserPreferenceMapper, UserPreference> implements UserPreferenceService {
}
