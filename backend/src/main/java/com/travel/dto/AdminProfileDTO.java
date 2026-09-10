package com.travel.dto;

import lombok.Data;

/**
 * 管理员个人信息修改参数
 */
@Data
public class AdminProfileDTO {

    /** 昵称 */
    private String nickname;

    /** 邮箱 */
    private String email;

    /** 手机号 */
    private String phone;

    /** 头像URL */
    private String avatar;
}
