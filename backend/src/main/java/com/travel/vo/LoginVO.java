package com.travel.vo;

import lombok.Data;

/**
 * 登录结果
 */
@Data
public class LoginVO {

    private String token;

    private Integer userId;

    private String username;

    /** 角色：user / admin / super */
    private String role;
}
