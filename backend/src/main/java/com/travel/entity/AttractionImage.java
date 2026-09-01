package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;


/**
 * 景点图片表
 */
@Data
@TableName("attraction_image")
public class AttractionImage {

    /**
     * 图片ID
     */
    @TableId(type = IdType.AUTO)
    private Integer imageId;

    /**
     * 景点ID
     */
    private Integer attractionId;

    /**
     * 图片URL
     */
    private String imageUrl;

    /**
     * 排序号
     */
    private Integer sortOrder;
}
