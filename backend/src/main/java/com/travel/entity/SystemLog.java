package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统行为日志表（AOP 切面自动记录全平台写操作行为）
 */
@TableName("system_log")
@Data
public class SystemLog {

    /**
     * 日志ID
     */
    @TableId(type = IdType.AUTO)
    private Integer logId;

    /**
     * 操作用户ID
     */
    private Integer userId;

    /**
     * 操作用户名
     */
    private String username;

    /**
     * 角色：user/admin/super
     */
    private String role;

    /**
     * 操作内容（人可读描述）
     */
    private String operation;

    /**
     * 请求方法：GET/POST/PUT/DELETE
     */
    private String method;

    /**
     * 请求URI
     */
    private String uri;

    /**
     * 业务模块
     */
    private String module;

    /**
     * 操作类型：新增/修改/删除/登录等
     */
    private String action;

    /**
     * 请求参数（JSON，截断存储）
     */
    private String params;

    /**
     * 耗时（毫秒）
     */
    private Integer durationMs;

    /**
     * 结果：1成功 0失败
     */
    private Integer statusCode;

    /**
     * 失败原因
     */
    private String errorMessage;

    /**
     * IP地址
     */
    private String ip;

    /**
     * 操作时间
     */
    private LocalDateTime createTime;
}
