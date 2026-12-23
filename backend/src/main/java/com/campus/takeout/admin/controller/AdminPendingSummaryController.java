package com.campus.takeout.admin.controller;

import com.campus.takeout.admin.dto.AdminPendingSummaryView;
import com.campus.takeout.admin.service.AdminPendingSummaryService;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.Result;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.security.AuthInterceptor;
import com.campus.takeout.user.entity.SysUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端 - 待审核任务汇总。仅 ADMIN 角色可访问。
 */
@Tag(name = "管理端-待审核汇总")
@RestController
@RequestMapping("/admin/pending-summary")
public class AdminPendingSummaryController {

    private final AdminPendingSummaryService adminPendingSummaryService;

    public AdminPendingSummaryController(AdminPendingSummaryService adminPendingSummaryService) {
        this.adminPendingSummaryService = adminPendingSummaryService;
    }

    @Operation(summary = "待审核任务数量汇总（商家入驻 / 店铺资料修改 / 店铺举报）")
    @GetMapping
    public Result<AdminPendingSummaryView> summary(
            @RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole) {
        requireAdmin(userRole);
        return Result.ok(adminPendingSummaryService.summary());
    }

    private void requireAdmin(String userRole) {
        if (!SysUser.ROLE_ADMIN.equals(userRole)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }
}
