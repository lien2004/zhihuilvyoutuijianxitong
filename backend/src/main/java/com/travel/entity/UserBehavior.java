package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户行为记录表
 */
@Data
@TableName("user_behavior")
public class UserBehavior {

    /**
     * 行为ID
     */
    @TableId(type = IdType.AUTO)
    private Integer behaviorId;

    /**
     * 用户ID
     */
    private Integer userId;

    /**
     * 行为对象类型：attraction/hotel/restaurant/route/note
     */
    private String itemType;

    /**
     * 对象ID
     */
    private Integer itemId;

    /**
     * 行为类型：view/favorite/rate/share/click
     */
    private String actionType;

    /**
     * 行为时间
     */
    private LocalDateTime createTime;
}
