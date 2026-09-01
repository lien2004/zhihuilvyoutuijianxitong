package com.travel.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.entity.TravelNews;

/**
 * 旅游资讯表 Service
 */
public interface TravelNewsService extends IService<TravelNews> {

    /** 分页查询已发布资讯 */
    IPage<TravelNews> pageQuery(Integer page, Integer size, String keyword, Integer destinationId);

    /** 查看已发布资讯详情，并将浏览量 +1 */
    TravelNews detailAndIncrementView(Integer newsId);
}
