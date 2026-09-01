package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理员表
 */
@Data
@TableName("admin")
public class Admin {

    /**
     * 管理员ID
     */
    @TableId(type = IdType.AUTO)
    private Integer adminId;

    /**
     * 管理员用户名
     */
    private String username;

    /**
     * 密码（BCrypt加密存储）
     */
    private String password;

    /**
     * 角色：super/admin
     */
    private String role;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
