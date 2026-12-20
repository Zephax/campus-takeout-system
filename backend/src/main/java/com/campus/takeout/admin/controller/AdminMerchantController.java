package com.campus.takeout.admin.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.admin.dto.MerchantAuditRequest;
import com.campus.takeout.admin.dto.MerchantView;
import com.campus.takeout.admin.dto.ShopControlRequest;
import com.campus.takeout.admin.dto.ShopStatusRequest;
import com.campus.takeout.admin.service.AdminMerchantService;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.Result;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.security.AuthInterceptor;
import com.campus.takeout.user.entity.SysUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端 - 商家管理。仅 ADMIN 角色可访问。
 * <p>
 * 登录态由 AuthInterceptor 统一校验，这里只做角色校验；
 * 完整路径带 context-path，例如 GET /api/admin/merchants。
 */
@Tag(name = "管理端-商家")
@RestController
@RequestMapping("/admin/merchants")
public class AdminMerchantController {

    private final AdminMerchantService adminMerchantService;

    public AdminMerchantController(AdminMerchantService adminMerchantService) {
        this.adminMerchantService = adminMerchantService;
    }

    @Operation(summary = "商家分页查询（名称/店铺/电话关键字，审核状态过滤）")
    @GetMapping
    public Result<Page<MerchantView>> page(@RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) String auditStatus,
                                           @RequestParam(defaultValue = "1") long page,
                                           @RequestParam(defaultValue = "10") long size) {
        requireAdmin(userRole);
        return Result.ok(adminMerchantService.page(keyword, auditStatus, page, size));
    }

    @Operation(summary = "商家入驻审核（APPROVED 通过 / REJECTED 驳回，驳回必填原因）")
    @PutMapping("/{id}/audit")
    public Result<MerchantView> audit(@RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                      @RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long operatorId,
                                      @PathVariable Long id,
                                      @Valid @RequestBody MerchantAuditRequest request) {
        requireAdmin(userRole);
        return Result.ok(adminMerchantService.audit(id, request.getAuditStatus(), request.getRejectReason(), operatorId));
    }

    @Operation(summary = "商家店铺营业状态控制（OPEN 开店 / CLOSED 打烊）")
    @PutMapping("/{id}/shop-status")
    public Result<MerchantView> updateShopStatus(@RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                                 @RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long operatorId,
                                                 @PathVariable Long id,
                                                 @Valid @RequestBody ShopStatusRequest request) {
        requireAdmin(userRole);
        return Result.ok(adminMerchantService.updateShopStatus(id, request.getBusinessStatus(), operatorId));
    }

    @Operation(summary = "管理员强制关闭 / 解除强制关闭店铺")
    @PutMapping("/{id}/shop-control")
    public Result<MerchantView> controlShop(@RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                            @RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long operatorId,
                                            @PathVariable Long id,
                                            @Valid @RequestBody ShopControlRequest request) {
        requireAdmin(userRole);
        return Result.ok(adminMerchantService.controlShop(
                id, request.getAction(), request.getReason(), operatorId));
    }

    private void requireAdmin(String userRole) {
        if (!SysUser.ROLE_ADMIN.equals(userRole)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }
}