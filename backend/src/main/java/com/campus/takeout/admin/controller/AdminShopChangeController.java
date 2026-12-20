package com.campus.takeout.admin.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.admin.dto.AdminShopChangeDetailView;
import com.campus.takeout.admin.dto.AdminShopChangeRequestView;
import com.campus.takeout.admin.dto.ShopChangeAuditRequest;
import com.campus.takeout.admin.service.AdminShopChangeService;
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
 * 管理端 - 店铺资料修改审核。仅 ADMIN 角色可访问。
 */
@Tag(name = "管理端-店铺资料审核")
@RestController
@RequestMapping("/admin/shop-change-requests")
public class AdminShopChangeController {

    private final AdminShopChangeService adminShopChangeService;

    public AdminShopChangeController(AdminShopChangeService adminShopChangeService) {
        this.adminShopChangeService = adminShopChangeService;
    }

    @Operation(summary = "店铺资料修改申请分页查询")
    @GetMapping
    public Result<Page<AdminShopChangeRequestView>> page(@RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                                         @RequestParam(required = false) String keyword,
                                                         @RequestParam(required = false) String auditStatus,
                                                         @RequestParam(defaultValue = "1") long page,
                                                         @RequestParam(defaultValue = "10") long size) {
        requireAdmin(userRole);
        return Result.ok(adminShopChangeService.page(keyword, auditStatus, page, size));
    }

    @Operation(summary = "店铺资料修改申请详情（含前后快照对比）")
    @GetMapping("/{id}")
    public Result<AdminShopChangeDetailView> detail(@RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                                    @PathVariable Long id) {
        requireAdmin(userRole);
        return Result.ok(adminShopChangeService.detail(id));
    }

    @Operation(summary = "审核店铺资料修改申请（APPROVED 通过 / REJECTED 驳回）")
    @PutMapping("/{id}/audit")
    public Result<AdminShopChangeDetailView> audit(@RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                                   @RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long operatorId,
                                                   @PathVariable Long id,
                                                   @Valid @RequestBody ShopChangeAuditRequest request) {
        requireAdmin(userRole);
        return Result.ok(adminShopChangeService.audit(
                id, request.getAuditStatus(), request.getRejectReason(), operatorId));
    }

    private void requireAdmin(String userRole) {
        if (!SysUser.ROLE_ADMIN.equals(userRole)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }
}
