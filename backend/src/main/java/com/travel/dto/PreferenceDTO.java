package com.travel.dto;

import lombok.Data;

/**
 * 用户旅游偏好设置
 */
@Data
public class PreferenceDTO {

    /** 偏好旅游类型，多个用英文逗号分隔，如：自然风光,历史古迹 */
    private String preferredType;

    /** 消费水平：1低 2中 3高 */
    private Integer budgetLevel;

    /** 出行方式：自由行/跟团游/自驾游等 */
    private String travelStyle;

    /** 偏好季节：春/夏/秋/冬 */
    private String preferredSeason;
}
