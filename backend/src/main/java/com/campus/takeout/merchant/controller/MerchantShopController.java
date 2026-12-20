package com.campus.takeout.merchant.controller;

import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.Result;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.merchant.dto.CreateShopRequest;
import com.campus.takeout.merchant.dto.MerchantOnboardingView;
import com.campus.takeout.merchant.dto.MerchantReapplyRequest;
import com.campus.takeout.merchant.dto.MerchantShopProfileView;
import com.campus.takeout.merchant.dto.ShopChangeRequestView;
import com.campus.takeout.merchant.dto.ShopProfileUpdateRequest;
import com.campus.takeout.merchant.dto.ShopStatusRequest;
import com.campus.takeout.merchant.dto.ShopTypeOption;
import com.campus.takeout.merchant.dto.ShopView;
import com.campus.takeout.merchant.service.MerchantShopChangeService;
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
 */
@Tag(name = "商家-店铺")
@RestController
@RequestMapping("/merchant")
public class MerchantShopController {

    private final MerchantShopService merchantShopService;
    private final MerchantShopChangeService merchantShopChangeService;

    public MerchantShopController(MerchantShopService merchantShopService,
                                  MerchantShopChangeService merchantShopChangeService) {
        this.merchantShopService = merchantShopService;
        this.merchantShopChangeService = merchantShopChangeService;
    }

    @Operation(summary = "商家入驻与开店引导状态")
    @GetMapping("/onboarding")
    public Result<MerchantOnboardingView> onboarding(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                                     @RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole) {
        requireMerchant(userRole);
        return Result.ok(merchantShopService.getOnboarding(userId));
    }

    @Operation(summary = "入驻被驳回后重新提交申请")
    @PutMapping("/onboarding/reapply")
    public Result<MerchantOnboardingView> reapply(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                                  @RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                                  @Valid @RequestBody(required = false) MerchantReapplyRequest request) {
        requireMerchant(userRole);
        return Result.ok(merchantShopService.reapply(userId, request));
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

    @Operation(summary = "商家开关自己的店铺（OPEN / CLOSED，管理员强制关闭时禁止开店）")
    @PutMapping("/shop/status")
    public Result<ShopView> updateStatus(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                         @RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                         @Valid @RequestBody ShopStatusRequest request) {
        requireMerchant(userRole);
        return Result.ok(merchantShopService.updateStatus(userId, request.getBusinessStatus()));
    }

    @Operation(summary = "店铺资料页（正式资料 + 最新修改申请状态）")
    @GetMapping("/shop/profile")
    public Result<MerchantShopProfileView> profile(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                                   @RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole) {
        requireMerchant(userRole);
        return Result.ok(merchantShopChangeService.getProfile(userId));
    }

    @Operation(summary = "提交店铺资料修改申请（待审核期间禁止重复提交）")
    @PostMapping("/shop/change-requests")
    public Result<ShopChangeRequestView> submitChangeRequest(
            @RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
            @RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
            @Valid @RequestBody ShopProfileUpdateRequest request) {
        requireMerchant(userRole);
        return Result.ok(merchantShopChangeService.submit(userId, request));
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
