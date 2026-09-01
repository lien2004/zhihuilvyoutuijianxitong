package com.travel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.RouteAttraction;
import com.travel.mapper.RouteAttractionMapper;
import com.travel.service.RouteAttractionService;
import org.springframework.stereotype.Service;

/**
 * 路线景点关联表 Service 实现
 */
@Service
public class RouteAttractionServiceImpl extends ServiceImpl<RouteAttractionMapper, RouteAttraction> implements RouteAttractionService {
}
