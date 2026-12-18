package com.campus.takeout.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 商家注册请求体。role 由后端强制写 MERCHANT，不接受前端传入。
 */
@Data
public class MerchantRegisterRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 50, message = "用户名长度需为 3-50 个字符")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度需为 6-32 个字符")
    private String password;

    @Size(max = 50, message = "昵称最长 50 个字符")
    private String nickname;

    /** 可选：不传或传空串均可，非空时必须是 11 位手机号 */
    @Pattern(regexp = "^$|^1\\d{10}$", message = "手机号格式不正确")
    private String phone;

    @NotBlank(message = "商家名称不能为空")
    @Size(max = 100, message = "商家名称最长 100 个字符")
    private String merchantName;

    @NotBlank(message = "联系电话不能为空")
    @Pattern(regexp = "^1\\d{10}$", message = "联系电话格式不正确")
    private String contactPhone;
}