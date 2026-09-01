package com.travel.security;

import cn.hutool.json.JSONUtil;
import com.travel.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;

/**
 * 登录拦截器：
 *  1. 公开的 GET 浏览接口（景点/酒店/餐饮/资讯/目的地/分类）免登录，有 token 时仍解析出用户
 *  2. 其余 /api/** 接口必须携带有效 token
 *  3. /api/admin/** 仅管理员可访问
 */
@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    /** 无需登录即可 GET 访问的前缀 */
    private static final List<String> PUBLIC_GET_PREFIXES = List.of(
            "/api/attractions", "/api/hotels", "/api/restaurants", "/api/news",
            "/api/destinations", "/api/categories", "/api/routes", "/api/reviews", "/api/recommend",
            "/api/screen", "/api/location", "/api/notes", "/api/route-plan"
    );

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 预检请求直接放行
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        String uri = request.getRequestURI();
        // 定位服务（GET/POST 均需免登录）
        if (uri.startsWith("/api/location/")) {
            return true;
        }
        boolean publicGet = HttpMethod.GET.matches(request.getMethod())
                && PUBLIC_GET_PREFIXES.stream().anyMatch(p -> uri.equals(p) || uri.startsWith(p + "/"));

        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            try {
                // 有 token 就解析出来放入上下文（公开接口也带上，便于后续记录用户行为）
                UserContext.set(jwtUtil.parseToken(auth.substring(7)));
            } catch (Exception ignored) {
                if (!publicGet) {
                    return reject(response, 401, "未登录或登录已过期，请重新登录");
                }
            }
        } else if (!publicGet) {
            return reject(response, 401, "未登录或登录已过期，请重新登录");
        }

        // 后台管理接口仅管理员可访问
        LoginUser user = UserContext.get();
        if (uri.startsWith("/api/admin") && (user == null || !"admin".equals(user.role()) && !"super".equals(user.role()))) {
            return reject(response, 403, "无权访问，请使用管理员账号登录");
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.remove();
    }

    private boolean reject(HttpServletResponse response, int code, String message) throws Exception {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(JSONUtil.toJsonStr(Result.fail(code, message)));
        return false;
    }
}
