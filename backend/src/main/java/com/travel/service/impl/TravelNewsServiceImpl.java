package com.travel.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.TravelNews;
import com.travel.mapper.TravelNewsMapper;
import com.travel.service.TravelNewsService;
import org.springframework.stereotype.Service;

/**
 * 旅游资讯表 Service 实现
 */
@Service
public class TravelNewsServiceImpl extends ServiceImpl<TravelNewsMapper, TravelNews> implements TravelNewsService {

    @Override
    public IPage<TravelNews> pageQuery(Integer page, Integer size, String keyword, Integer destinationId) {
        LambdaQueryWrapper<TravelNews> wrapper = new LambdaQueryWrapper<TravelNews>()
                .like(StrUtil.isNotBlank(keyword), TravelNews::getTitle, keyword)
                .eq(destinationId != null, TravelNews::getDestinationId, destinationId)
                .eq(TravelNews::getStatus, 1)
                .orderByDesc(TravelNews::getCreateTime);
        return page(new Page<>(page == null ? 1 : page, size == null ? 10 : size), wrapper);
    }

    @Override
    public TravelNews detailAndIncrementView(Integer newsId) {
        TravelNews news = getById(newsId);
        if (news == null || (news.getStatus() != null && news.getStatus() == 0)) {
            return null;
        }
        update(new LambdaUpdateWrapper<TravelNews>()
                .eq(TravelNews::getNewsId, newsId)
                .setSql("view_count = view_count + 1"));
        news.setViewCount((news.getViewCount() == null ? 0 : news.getViewCount()) + 1);
        return news;
    }
}
