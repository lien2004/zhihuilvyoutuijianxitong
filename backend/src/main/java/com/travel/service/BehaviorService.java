package com.travel.service;

import com.travel.entity.UserBehavior;
import com.travel.mapper.UserBehaviorMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * 用户行为埋点（view/favorite/rate 等），为推荐算法积累数据
 * 唯一索引 (user, item, action)：同一行为只记录一次，重复记录静默忽略
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BehaviorService {

    private final UserBehaviorMapper behaviorMapper;

    public void record(Integer userId, String itemType, Integer itemId, String actionType) {
        if (userId == null || itemId == null) {
            return;
        }
        try {
            UserBehavior behavior = new UserBehavior();
            behavior.setUserId(userId);
            behavior.setItemType(itemType);
            behavior.setItemId(itemId);
            behavior.setActionType(actionType);
            behaviorMapper.insert(behavior);
        } catch (DuplicateKeyException ignored) {
            // 已记录过该行为，忽略
        } catch (Exception e) {
            // 埋点失败不影响主流程
            log.warn("行为埋点失败: {} {} {} {}", userId, itemType, itemId, actionType);
        }
    }
}
