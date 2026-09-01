package com.travel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.Destination;
import com.travel.mapper.DestinationMapper;
import com.travel.service.DestinationService;
import org.springframework.stereotype.Service;

/**
 * 目的地表 Service 实现
 */
@Service
public class DestinationServiceImpl extends ServiceImpl<DestinationMapper, Destination> implements DestinationService {
}
