package com.travel.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.entity.TravelNote;

import java.util.Map;

/**
 * 旅游攻略（游记）Service
 */
public interface TravelNoteService extends IService<TravelNote> {

    /** 已发布攻略分页（标题/内容/目的地智能搜索） */
    IPage<TravelNote> pageQuery(Integer page, Integer size, String keyword, Integer destinationId);

    /** 详情（浏览量+1） */
    TravelNote detailAndIncrementView(Integer noteId);

    /** 发布攻略 */
    TravelNote publish(Integer userId, TravelNote note);

    /** 点赞（按用户行为表去重），返回最新点赞数与是否已赞 */
    Map<String, Object> like(Integer userId, Integer noteId);
}
