package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户偏好表
 */
@Data
@TableName("user_preference")
public class UserPreference {

    /**
     * 偏好ID
     */
    @TableId(type = IdType.AUTO)
    private Integer preferenceId;

    /**
     * 用户ID
     */
    private Integer userId;

    /**
     * 偏好旅游类型
     */
    private String preferredType;

    /**
     * 消费水平：1低 2中 3高
     */
    private Integer budgetLevel;

    /**
     * 出行方式
     */
    private String travelStyle;

    /**
     * 偏好季节
     */
    private String preferredSeason;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
