package com.travel.service;

import com.travel.vo.RecommendItemVO;

import java.util.List;

/**
 * 推荐引擎 Service：CB(基于内容) + CF(协同过滤) + 热度 的混合推荐
 */
public interface RecommendService {

    /**
     * 个性化推荐（景点）
     * 登录且有行为数据 -> Hybrid 混合推荐；新用户（冷启动）-> 全网热门兜底
     */
    List<RecommendItemVO> recommendForUser(Integer userId, int topK);

    /** 相似推荐（详情页"看了又看"）：同分类/同目的地/标签重合度 */
    List<RecommendItemVO> similarAttractions(Integer attractionId, int topK);

    /** 推荐点击回写：标记用户点击了某条推荐（用于点击率统计） */
    void markClicked(Integer userId, Integer recommendationId);
}
