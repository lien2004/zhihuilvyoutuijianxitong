package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户收藏表
 */
@Data
@TableName("user_favorite")
public class UserFavorite {

    /**
     * 收藏ID
     */
    @TableId(type = IdType.AUTO)
    private Integer favoriteId;

    /**
     * 用户ID
     */
    private Integer userId;

    /**
     * 收藏对象类型：attraction/hotel/restaurant/route/note
     */
    private String itemType;

    /**
     * 对象ID
     */
    private Integer itemId;

    /**
     * 收藏时间
     */
    private LocalDateTime createTime;
}
