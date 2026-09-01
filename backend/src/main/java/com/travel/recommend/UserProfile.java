package com.travel.recommend;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户画像（推荐算法的中间模型）
 * 由 显式偏好(user_preference) + 隐式行为(user_behavior/review) 融合而成
 */
@Data
public class UserProfile {

    private Integer userId;

    /** 对各景点分类的偏好分：categoryId -> 权重和 */
    private Map<Integer, Double> categoryAffinity = new HashMap<>();

    /** 对各目的地的偏好分：destinationId -> 权重和 */
    private Map<Integer, Double> destinationAffinity = new HashMap<>();

    /** 用户交互过的景点平均票价（用于价格匹配） */
    private Double avgPrice;

    /** 偏好消费水平：1低 2中 3高（来自偏好表） */
    private Integer budgetLevel = 2;

    /** 显式偏好类型名称（逗号分隔，如：自然风光,历史古迹） */
    private String preferredTypeNames;

    /** 交互过的景点数（用于冷启动判断） */
    private int interactionCount;

    /** 行为权重：浏览的景点ID -> 行为分 */
    private Map<Integer, Double> itemScores = new HashMap<>();

    /** 是否冷启动用户（无任何行为数据） */
    public boolean isCold() {
        return interactionCount == 0;
    }
}
