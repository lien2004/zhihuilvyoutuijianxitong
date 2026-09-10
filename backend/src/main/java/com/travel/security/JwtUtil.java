package com.travel.security;

import com.travel.service.SystemConfigService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具类：生成 / 解析 token。
 * 登录有效期优先读 system_config 表的 login_expire_hours（后台可动态调整），
 * 未配置或读取失败时回退到 travel.jwt.expire-hours
 */
@Component
public class JwtUtil {

    @Value("${travel.jwt.secret}")
    private String secret;

    @Value("${travel.jwt.expire-hours}")
    private Long expireHours;

    private final SystemConfigService systemConfigService;

    public JwtUtil(SystemConfigService systemConfigService) {
        this.systemConfigService = systemConfigService;
    }

    private SecretKey key() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成 token
     *
     * @param role 角色：user / admin / super
     */
    public String createToken(Integer userId, String username, String role) {
        long hours = expireHours;
        try {
            long configured = systemConfigService.getLongValue("login_expire_hours", expireHours);
            if (configured > 0) {
                hours = configured;
            }
        } catch (Exception ignored) {
            // 配置读取失败回退 yml 默认值
        }
        long expireMs = hours * 3600 * 1000L;
        return Jwts.builder()
                .claim("uid", userId)
                .claim("username", username)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expireMs))
                .signWith(key())
                .compact();
    }

    /**
     * 解析 token，token 无效或过期时抛出异常
     */
    public LoginUser parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return new LoginUser(
                claims.get("uid", Integer.class),
                claims.get("username", String.class),
                claims.get("role", String.class)
        );
    }
}
