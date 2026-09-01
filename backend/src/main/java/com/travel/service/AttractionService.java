package com.travel.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.entity.Attraction;

/**
 * 景点表 Service
 */
public interface AttractionService extends IService<Attraction> {

    /**
     * 分页筛选查询（仅上架）
     *
     * @param sort 排序：hot 浏览量 / rating 评分 / priceAsc 价格升序 / priceDesc 价格降序
     */
    IPage<Attraction> pageQuery(Integer page, Integer size, String keyword,
                                Integer destinationId, Integer categoryId, String sort);

    /** 查看详情，并将浏览量 +1 */
    Attraction detailAndIncrementView(Integer attractionId);
}
