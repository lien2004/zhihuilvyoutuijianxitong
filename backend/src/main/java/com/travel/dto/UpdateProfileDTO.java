package com.travel.dto;

import lombok.Data;

/**
 * 个人信息修改参数
 */
@Data
public class UpdateProfileDTO {

    private String email;

    private String phone;

    /** 性别：0女 1男 2保密 */
    private Integer gender;

    private String avatar;
}
