package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 旅游资讯表
 */
@Data
@TableName("travel_news")
public class TravelNews {

    /**
     * 资讯ID
     */
    @TableId(type = IdType.AUTO)
    private Integer newsId;

    /**
     * 资讯标题
     */
    private String title;

    /**
     * 摘要
     */
    private String summary;

    /**
     * 资讯内容（富文本）
     */
    private String content;

    /**
     * 封面图片
     */
    private String coverImage;

    /**
     * 关联目的地ID
     */
    private Integer destinationId;

    /**
     * 标签
     */
    private String tags;

    /**
     * 浏览次数
     */
    private Integer viewCount;

    /**
     * 状态：0下架 1发布
     */
    private Integer status;

    /**
     * 发布管理员ID
     */
    private Integer adminId;

    /**
     * 发布时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
