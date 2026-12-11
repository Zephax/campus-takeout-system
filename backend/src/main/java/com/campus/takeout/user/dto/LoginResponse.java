package com.campus.takeout.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录响应：前端拿到 token 后放入 Authorization 头，并缓存 userInfo 用于展示。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {

    private String token;

    private UserInfo userInfo;
}
