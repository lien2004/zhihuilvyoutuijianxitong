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

    /** 行为权重：浏览的景点ID -> 行为分（已按权重+时间衰减计算） */
    private Map<Integer, Double> itemScores = new HashMap<>();

    /**
     * 是否冷启动用户：既没有任何行为数据，也没有设置任何偏好。
     * 只有偏好没有行为时不算冷启动——偏好作为画像初值，走基于内容推荐。
     */
    public boolean isCold() {
        return interactionCount == 0 && !hasExplicitPreference();
    }

    /** 是否设置了显式偏好（注册或个人中心填写的偏好类型） */
    public boolean hasExplicitPreference() {
        return preferredTypeNames != null && !preferredTypeNames.isBlank();
    }
}
