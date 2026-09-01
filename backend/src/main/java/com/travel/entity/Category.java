package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;


/**
 * 分类表
 */
@Data
@TableName("category")
public class Category {

    /**
     * 分类ID
     */
    @TableId(type = IdType.AUTO)
    private Integer categoryId;

    /**
     * 分类名称
     */
    private String name;

    /**
     * 分类类型：attraction/hotel/restaurant
     */
    private String type;

    /**
     * 父分类ID
     */
    private Integer parentId;

    /**
     * 排序号
     */
    private Integer sortOrder;
}
