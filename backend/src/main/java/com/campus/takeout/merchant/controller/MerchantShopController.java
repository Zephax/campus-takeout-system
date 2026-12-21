package com.campus.takeout.merchant.controller;

import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.Result;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.merchant.dto.CreateShopRequest;
import com.campus.takeout.merchant.dto.ShopStatusRequest;
import com.campus.takeout.merchant.dto.ShopTypeOption;
import com.campus.takeout.merchant.dto.ShopUpdateRequest;
import com.campus.takeout.merchant.dto.ShopView;
import com.campus.takeout.merchant.service.MerchantShopService;
import com.campus.takeout.security.AuthInterceptor;
import com.campus.takeout.user.entity.SysUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商家端 - 我的店铺。仅 MERCHANT 角色可访问。
 * <p>
 * 登录态由 AuthInterceptor 统一校验，身份信息取自 request attribute，
 * 不信任任何前端传入的参数；完整路径带 context-path，例如 POST /api/merchant/shops。
 * </p>
 */
@Tag(name = "商家-店铺")
@RestController
@RequestMapping("/merchant")
public class MerchantShopController {

    private final MerchantShopService merchantShopService;

    public MerchantShopController(MerchantShopService merchantShopService) {
        this.merchantShopService = merchantShopService;
    }

    @Operation(summary = "创建店铺（按店铺类型初始化差异化菜品，初始打烊）")
    @PostMapping("/shops")
    public Result<ShopView> create(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                   @RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                   @Valid @RequestBody CreateShopRequest request) {
        requireMerchant(userRole);
        return Result.ok(merchantShopService.create(userId, request));
    }

    @Operation(summary = "查询当前商家的店铺（未创建时 data 为 null）")
    @GetMapping("/shop")
    public Result<ShopView> mine(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                 @RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole) {
        requireMerchant(userRole);
        return Result.ok(merchantShopService.getMyShop(userId));
    }

    @Operation(summary = "商家开关自己的店铺（OPEN / CLOSED）")
    @PutMapping("/shop/status")
    public Result<ShopView> updateStatus(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                         @RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                         @Valid @RequestBody ShopStatusRequest request) {
        requireMerchant(userRole);
        return Result.ok(merchantShopService.updateStatus(userId, request.getBusinessStatus()));
    }

    @Operation(summary = "编辑店铺基本资料（名称/简介/地址/配送费/配送与自取开关）")
    @PutMapping("/shop")
    public Result<ShopView> update(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                   @RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                   @Valid @RequestBody ShopUpdateRequest request) {
        requireMerchant(userRole);
        return Result.ok(merchantShopService.update(userId, request));
    }

    @Operation(summary = "可用店铺类型列表（供前端下拉选择）")
    @GetMapping("/shop-types")
    public Result<List<ShopTypeOption>> shopTypes(@RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole) {
        requireMerchant(userRole);
        return Result.ok(merchantShopService.listShopTypes());
    }

    private void requireMerchant(String userRole) {
        if (!SysUser.ROLE_MERCHANT.equals(userRole)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }
}