package com.campus.takeout.user.controller;

import com.campus.takeout.common.Result;
import com.campus.takeout.security.AuthInterceptor;
import com.campus.takeout.user.dto.LoginRequest;
import com.campus.takeout.user.dto.LoginResponse;
import com.campus.takeout.user.dto.RegisterRequest;
import com.campus.takeout.user.dto.UserInfo;
import com.campus.takeout.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口。完整路径带 context-path，例如 POST /api/auth/login。
 */
@Tag(name = "认证")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "学生注册")
    @PostMapping("/register")
    public Result<UserInfo> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok(userService.register(request));
    }

    @Operation(summary = "登录并返回令牌")
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(userService.login(request));
    }

    @Operation(summary = "获取当前登录用户")
    @GetMapping("/info")
    public Result<UserInfo> info(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId) {
        return Result.ok(userService.getInfo(userId));
    }
}
