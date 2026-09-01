package com.travel.security;

/**
 * 当前登录用户上下文（基于 ThreadLocal，仅当前请求线程内有效）
 * 用法：UserContext.getUserId() 获取当前登录用户ID
 */
public class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Integer getUserId() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.userId();
    }

    public static void remove() {
        HOLDER.remove();
    }
}
