package com.travel.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.entity.UserFavorite;

import java.util.Map;

/**
 * 用户收藏表 Service
 */
public interface UserFavoriteService extends IService<UserFavorite> {

    /** 收藏 / 取消收藏（切换），返回切换后的状态 */
    boolean toggle(Integer userId, String itemType, Integer itemId);

    /** 是否已收藏 */
    boolean isFavorited(Integer userId, String itemType, Integer itemId);

    /** 我的收藏分页（带项目名称） */
    IPage<Map<String, Object>> pageMy(Integer userId, String itemType, Integer page, Integer size);
}
