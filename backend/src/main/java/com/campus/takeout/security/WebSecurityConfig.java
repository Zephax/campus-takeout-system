package com.campus.takeout.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 鉴权拦截器注册。放在 security 包内，避免与 config 包（公共区域）产生修改冲突。
 * <p>
 * 路径均为相对 server.servlet.context-path=/api 的 MVC 路径，写 "/auth/login" 而非 "/api/auth/login"。
 */
@Configuration
public class WebSecurityConfig implements WebMvcConfigurer {

    /**
     * 免登录白名单：
     * 认证接口、健康检查、Knife4j 文档静态资源、favicon，以及 /error
     * （不排除 /error 会把容器转发的 500 也变成 401，掩盖真实错误）。
     */
    private static final String[] WHITELIST = {
            "/auth/login",
            "/auth/register",
            "/auth/register/merchant",
            "/health",
            "/doc.html",
            "/webjars/**",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-resources/**",
            "/favicon.ico",
            "/error"
    };

    private final AuthInterceptor authInterceptor;

    public WebSecurityConfig(AuthInterceptor authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(WHITELIST);
    }
}
