package com.travel.common;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解：标注在 Controller 方法上，指定该操作的业务模块与动作名称。
 * 未标注的写操作（POST/PUT/DELETE）由 OpLogAspect 按请求自动推导模块与动作
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface OpLog {

    /** 业务模块，如：用户管理 */
    String module() default "";

    /** 操作类型，如：登录 / 重置密码 */
    String action() default "";
}
