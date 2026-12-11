package com.campus.takeout.security;

import com.campus.takeout.common.Result;
import com.campus.takeout.common.ResultCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * 登录鉴权拦截器：校验 Authorization: Bearer &lt;token&gt;。
 * <p>
 * 校验通过后把 userId / role 放进 request attribute，Controller 用
 * {@code @RequestAttribute(AuthInterceptor.ATTR_USER_ID)} 取用，业务层无需重复解析。
 * <p>
 * 失败时直接写 HTTP 401 + 统一 Result 结构，而不是抛异常：因为 GlobalExceptionHandler
 * 会把异常包装成 HTTP 200，前端 request.js 的 401 分支（清 token 并跳登录）依赖真实状态码。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String ATTR_USER_ID = "userId";
    public static final String ATTR_USER_ROLE = "userRole";

    private static final String BEARER_PREFIX = "Bearer ";
    private static final Logger log = LoggerFactory.getLogger(AuthInterceptor.class);

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(JwtUtil jwtUtil, ObjectMapper objectMapper) {
        this.jwtUtil = jwtUtil;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        // CORS 预检不带 Authorization 头，必须直接放行，否则浏览器预检失败
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return reject(response, "未登录，请先登录");
        }

        String token = header.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            return reject(response, "未登录，请先登录");
        }

        try {
            Claims claims = jwtUtil.parse(token);
            request.setAttribute(ATTR_USER_ID, Long.valueOf(claims.getSubject()));
            request.setAttribute(ATTR_USER_ROLE, claims.get("role", String.class));
            return true;
        } catch (Exception e) {
            // token 过期、签名不匹配、格式非法都走这里
            log.debug("令牌校验失败：{}", e.getMessage());
            return reject(response, "登录已过期，请重新登录");
        }
    }

    private boolean reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(ResultCode.UNAUTHORIZED.getCode());
        response.setContentType("application/json;charset=UTF-8");
        objectMapper.writeValue(response.getWriter(),
                Result.fail(ResultCode.UNAUTHORIZED.getCode(), message));
        return false;
    }
}
