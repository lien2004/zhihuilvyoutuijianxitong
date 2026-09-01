package com.travel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.AttractionImage;
import com.travel.mapper.AttractionImageMapper;
import com.travel.service.AttractionImageService;
import org.springframework.stereotype.Service;

/**
 * 景点图片表 Service 实现
 */
@Service
public class AttractionImageServiceImpl extends ServiceImpl<AttractionImageMapper, AttractionImage> implements AttractionImageService {
}
