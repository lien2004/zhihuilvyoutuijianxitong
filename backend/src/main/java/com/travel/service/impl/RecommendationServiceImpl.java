package com.travel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.Recommendation;
import com.travel.mapper.RecommendationMapper;
import com.travel.service.RecommendationService;
import org.springframework.stereotype.Service;

/**
 * 推荐记录表 Service 实现
 */
@Service
public class RecommendationServiceImpl extends ServiceImpl<RecommendationMapper, Recommendation> implements RecommendationService {
}
