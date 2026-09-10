package com.travel.common;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.travel.entity.SystemLog;
import com.travel.security.LoginUser;
import com.travel.security.UserContext;
import com.travel.service.SystemLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 行为日志切面：自动记录全平台所有写操作（POST/PUT/DELETE）。
 * - 模块/动作：优先取 @OpLog 注解，否则按 URI 前缀 + HTTP 方法推导
 * - 操作人：优先取登录上下文（UserContext），登录接口取入参 username
 * - 落库失败不影响业务主流程
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OpLogAspect {

    private final SystemLogService systemLogService;

    /** URI 前缀 -> 业务模块 */
    private static final Map<String, String> MODULE_MAP = Map.ofEntries(
            Map.entry("/api/auth", "认证管理"),
            Map.entry("/api/admin/users", "用户管理"),
            Map.entry("/api/admin/attractions", "景点管理"),
            Map.entry("/api/admin/hotels", "酒店管理"),
            Map.entry("/api/admin/restaurants", "餐饮管理"),
            Map.entry("/api/admin/destinations", "目的地管理"),
            Map.entry("/api/admin/orders", "门票订单"),
            Map.entry("/api/admin/bookings", "酒店预订"),
            Map.entry("/api/admin/reviews", "评价管理"),
            Map.entry("/api/admin/routes", "路线管理"),
            Map.entry("/api/admin/news", "资讯管理"),
            Map.entry("/api/admin/agents", "智能体配置"),
            Map.entry("/api/admin/configs", "系统配置"),
            Map.entry("/api/admin/logs", "操作日志"),
            Map.entry("/api/admin", "管理后台"),
            Map.entry("/api/orders", "门票订单"),
            Map.entry("/api/bookings", "酒店预订"),
            Map.entry("/api/reviews", "评价管理"),
            Map.entry("/api/notes", "旅游攻略"),
            Map.entry("/api/favorites", "收藏管理"),
            Map.entry("/api/routes", "路线管理"),
            Map.entry("/api/agent", "AI 智能体"),
            Map.entry("/api/user", "个人信息"));

    @Around("@within(org.springframework.web.bind.annotation.RestController)"
            + " && execution(* com.travel.controller..*(..))")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return joinPoint.proceed();
        }
        HttpServletRequest request = attrs.getRequest();
        String httpMethod = request.getMethod();
        // 只记录写操作行为
        if ("GET".equalsIgnoreCase(httpMethod) || "OPTIONS".equalsIgnoreCase(httpMethod)) {
            return joinPoint.proceed();
        }

        long start = System.currentTimeMillis();
        Throwable error = null;
        Object result = null;
        try {
            result = joinPoint.proceed();
            return result;
        } catch (Throwable e) {
            error = e;
            throw e;
        } finally {
            saveLog(joinPoint, request, httpMethod, start, error, result);
        }
    }

    private void saveLog(ProceedingJoinPoint joinPoint, HttpServletRequest request, String httpMethod,
                         long start, Throwable error, Object result) {
        try {
            SystemLog systemLog = new SystemLog();
            String uri = request.getRequestURI();

            // 操作人：登录上下文优先，登录接口从入参取 username
            LoginUser user = UserContext.get();
            if (user != null) {
                systemLog.setUserId(user.userId());
                systemLog.setUsername(user.username());
                systemLog.setRole(user.role());
            } else {
                systemLog.setUsername(guessUsername(joinPoint.getArgs()));
            }

            // 模块 / 动作：注解优先，否则按 URI 与 HTTP 方法推导
            OpLog opLog = ((MethodSignature) joinPoint.getSignature()).getMethod().getAnnotation(OpLog.class);
            String module = opLog != null && StrUtil.isNotBlank(opLog.module())
                    ? opLog.module() : resolveModule(uri);
            String action = opLog != null && StrUtil.isNotBlank(opLog.action())
                    ? opLog.action() : resolveAction(httpMethod);
            systemLog.setModule(module);
            systemLog.setAction(action);
            systemLog.setOperation(module + "-" + action + pathIdSuffix(uri));

            systemLog.setMethod(httpMethod);
            systemLog.setUri(uri);
            systemLog.setParams(serializeArgs(joinPoint.getArgs()));
            systemLog.setDurationMs((int) (System.currentTimeMillis() - start));
            systemLog.setStatusCode(error == null ? 1 : 0);
            systemLog.setErrorMessage(error == null ? null
                    : StrUtil.maxLength(error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage(), 480));
            systemLog.setIp(clientIp(request));
            systemLog.setCreateTime(java.time.LocalDateTime.now());
            systemLogService.save(systemLog);
        } catch (Exception e) {
            log.warn("操作日志落库失败: {}", e.getMessage());
        }
    }

    /** URI 前缀匹配业务模块 */
    private String resolveModule(String uri) {
        String best = "其他";
        int len = 0;
        for (Map.Entry<String, String> entry : MODULE_MAP.entrySet()) {
            String prefix = entry.getKey();
            if (uri.startsWith(prefix) && prefix.length() > len) {
                best = entry.getValue();
                len = prefix.length();
            }
        }
        return best;
    }

    private String resolveAction(String httpMethod) {
        return switch (httpMethod.toUpperCase()) {
            case "POST" -> "新增";
            case "PUT" -> "修改";
            case "DELETE" -> "删除";
            default -> httpMethod;
        };
    }

    /** 路径末尾的数字 ID，如 /api/admin/users/3 -> "(#3)" */
    private String pathIdSuffix(String uri) {
        String[] segments = uri.split("/");
        String last = segments[segments.length - 1];
        return last.matches("\\d+") ? "(#" + last + ")" : "";
    }

    /** 登录等无上下文场景：尝试从入参 DTO 中取 username 字段 */
    private String guessUsername(Object[] args) {
        for (Object arg : args) {
            if (arg == null || isSkipType(arg)) {
                continue;
            }
            try {
                Object username = cn.hutool.core.bean.BeanUtil.getProperty(arg, "username");
                if (username instanceof String s && StrUtil.isNotBlank(s)) {
                    return s;
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private String serializeArgs(Object[] args) {
        try {
            StringBuilder sb = new StringBuilder();
            for (Object arg : args) {
                if (arg == null || isSkipType(arg)) {
                    continue;
                }
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(JSONUtil.toJsonStr(arg));
            }
            return StrUtil.maxLength(maskPassword(sb.toString()), 1000);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isSkipType(Object arg) {
        return arg instanceof HttpServletRequest || arg instanceof HttpServletResponse
                || arg instanceof MultipartFile || arg instanceof byte[];
    }

    /** 简单脱敏：密码字段不落日志 */
    private String maskPassword(String json) {
        return json == null ? null
                : json.replaceAll("(\"(?:password|oldPassword|newPassword|apiKey)\"\\s*:\\s*\")([^\"]{0,6})[^\"]*(\")", "$1******$3");
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StrUtil.isNotBlank(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
