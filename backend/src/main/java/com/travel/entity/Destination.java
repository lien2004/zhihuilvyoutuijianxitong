package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 目的地表
 */
@Data
@TableName("destination")
public class Destination {

    /**
     * 目的地ID
     */
    @TableId(type = IdType.AUTO)
    private Integer destinationId;

    /**
     * 目的地名称
     */
    private String name;

    /**
     * 省份
     */
    private String province;

    /**
     * 城市
     */
    private String city;

    /**
     * 区/县
     */
    private String district;

    /**
     * 目的地描述
     */
    private String description;

    /**
     * 封面图片
     */
    private String imageUrl;

    /**
     * 标签（如：海岛、古城、亲子）
     */
    private String tags;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
