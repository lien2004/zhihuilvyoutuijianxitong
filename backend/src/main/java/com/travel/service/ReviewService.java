package com.travel.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.dto.ReviewDTO;
import com.travel.entity.Review;

import java.util.Map;

/**
 * 评价表 Service
 */
public interface ReviewService extends IService<Review> {

    /** 某对象的已通过评价分页（带用户名/头像） */
    IPage<Map<String, Object>> pageByItem(String itemType, Integer itemId, Integer page, Integer size);

    /** 提交评价（同一用户同一对象仅一条，重复提交视为修改），进入待审核 */
    void submit(Integer userId, ReviewDTO dto);

    /** 管理端分页（可按审核状态筛选，带用户名） */
    IPage<Map<String, Object>> adminPage(Integer page, Integer size, String itemType, Integer status);
}
