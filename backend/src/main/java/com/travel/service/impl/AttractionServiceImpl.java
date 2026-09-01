package com.travel.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.Attraction;
import com.travel.mapper.AttractionMapper;
import com.travel.service.AttractionService;
import org.springframework.stereotype.Service;

/**
 * 景点表 Service 实现
 */
@Service
public class AttractionServiceImpl extends ServiceImpl<AttractionMapper, Attraction> implements AttractionService {

    @Override
    public IPage<Attraction> pageQuery(Integer page, Integer size, String keyword,
                                       Integer destinationId, Integer categoryId, String sort) {
        LambdaQueryWrapper<Attraction> wrapper = new LambdaQueryWrapper<Attraction>()
                // 智能搜索：名称 / 描述 / 地址 任一命中
                .and(StrUtil.isNotBlank(keyword), w -> w
                        .like(Attraction::getName, keyword)
                        .or().like(Attraction::getDescription, keyword)
                        .or().like(Attraction::getAddress, keyword))
                .eq(destinationId != null, Attraction::getDestinationId, destinationId)
                .eq(categoryId != null, Attraction::getCategoryId, categoryId)
                .eq(Attraction::getStatus, 1);
        switch (StrUtil.blankToDefault(sort, "hot")) {
            case "rating" -> wrapper.orderByDesc(Attraction::getRating);
            case "priceAsc" -> wrapper.orderByAsc(Attraction::getTicketPrice);
            case "priceDesc" -> wrapper.orderByDesc(Attraction::getTicketPrice);
            case "want" -> wrapper.orderByDesc(Attraction::getWantCount);
            default -> wrapper.orderByDesc(Attraction::getViewCount);
        }
        return page(new Page<>(page == null ? 1 : page, size == null ? 10 : size), wrapper);
    }

    @Override
    public Attraction detailAndIncrementView(Integer attractionId) {
        Attraction attraction = getById(attractionId);
        if (attraction == null) {
            return null;
        }
        update(new LambdaUpdateWrapper<Attraction>()
                .eq(Attraction::getAttractionId, attractionId)
                .setSql("view_count = view_count + 1"));
        attraction.setViewCount((attraction.getViewCount() == null ? 0 : attraction.getViewCount()) + 1);
        return attraction;
    }
}
