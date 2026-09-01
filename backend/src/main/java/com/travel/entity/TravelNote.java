package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 游记表
 */
@Data
@TableName("travel_note")
public class TravelNote {

    /**
     * 游记ID
     */
    @TableId(type = IdType.AUTO)
    private Integer noteId;

    /**
     * 用户ID
     */
    private Integer userId;

    /**
     * 游记标题
     */
    private String title;

    /**
     * 游记内容（富文本）
     */
    private String content;

    /**
     * 目的地ID
     */
    private Integer destinationId;

    /**
     * 封面图片
     */
    private String coverImage;

    /**
     * 标签
     */
    private String tags;

    /**
     * 浏览次数
     */
    private Integer viewCount;

    /**
     * 点赞数
     */
    private Integer likeCount;

    /**
     * 状态：0草稿 1发布
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
