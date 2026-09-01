package com.travel.security;

/**
 * 登录用户信息（从 JWT 中解析出来，随请求存放在 ThreadLocal 中）
 */
public record LoginUser(Integer userId, String username, String role) {
}
