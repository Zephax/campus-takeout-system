package com.campus.takeout.user.controller;

import com.campus.takeout.common.Result;
import com.campus.takeout.user.dto.MerchantRegisterRequest;
import com.campus.takeout.user.dto.UserInfo;
import com.campus.takeout.user.service.MerchantRegisterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商家注册接口。完整路径带 context-path，例如 POST /api/auth/register/merchant。
 * 独立承载，不影响学生注册链路 AuthController.register。
 */
@Tag(name = "认证")
@RestController
@RequestMapping("/auth")
public class MerchantAuthController {

    private final MerchantRegisterService merchantRegisterService;

    public MerchantAuthController(MerchantRegisterService merchantRegisterService) {
        this.merchantRegisterService = merchantRegisterService;
    }

    @Operation(summary = "商家注册（提交入驻申请）")
    @PostMapping("/register/merchant")
    public Result<UserInfo> registerMerchant(@Valid @RequestBody MerchantRegisterRequest request) {
        return Result.ok(merchantRegisterService.register(request));
    }
}