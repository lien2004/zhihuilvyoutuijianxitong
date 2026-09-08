package com.travel.config;

import com.travel.security.JwtInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置：跨域 + 登录拦截器注册
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final JwtInterceptor jwtInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 景点图片等上传文件的静态映射：/uploads/** -> backend/uploads 目录
        // 以 classpath（target/classes）为锚定位 backend/，避免相对路径依赖进程工作目录：
        // IDEA 启动时工作目录是项目根而非 backend/，相对写法 file:uploads/ 会 404
        String uploadDir = locateUploadDir();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadDir + "/");
    }

    /** 定位 backend/uploads 绝对路径：优先工作目录下的 uploads，否则从 classpath 向上找 */
    private String locateUploadDir() {
        // 1. 工作目录即 backend/（命令行 mvn spring-boot:run）时直接命中
        java.nio.file.Path cwd = java.nio.file.Paths.get("uploads").toAbsolutePath().normalize();
        if (java.nio.file.Files.isDirectory(cwd)) {
            return cwd.toString();
        }
        // 2. classpath 锚定：.../backend/target/classes -> .../backend/uploads
        try {
            java.nio.file.Path classes = java.nio.file.Paths.get(
                    WebMvcConfig.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            java.nio.file.Path backend = classes.getParent() != null ? classes.getParent().getParent() : null;
            if (backend != null) {
                java.nio.file.Path dir = backend.resolve("uploads").normalize();
                if (java.nio.file.Files.isDirectory(dir)) {
                    return dir.toString();
                }
            }
        } catch (Exception ignored) {
        }
        // 兜底：保持旧行为
        return cwd.toString();
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // 开发环境放开跨域；生产环境建议改为前端具体域名
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
