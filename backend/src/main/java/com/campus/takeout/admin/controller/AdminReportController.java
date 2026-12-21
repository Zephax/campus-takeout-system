package com.campus.takeout.admin.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.Result;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.report.dto.ReportAuditRequest;
import com.campus.takeout.report.dto.ShopReportView;
import com.campus.takeout.report.service.ShopReportService;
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
 * 管理端 - 店铺举报审核。仅 ADMIN 角色可访问。
 * <p>
 * 登录态由 AuthInterceptor 统一校验，这里只做角色校验；
 * 完整路径带 context-path，例如 GET /api/admin/reports。
 */
@Tag(name = "管理端-店铺举报审核")
@RestController
@RequestMapping("/admin/reports")
public class AdminReportController {

    private final ShopReportService reportService;

    public AdminReportController(ShopReportService reportService) {
        this.reportService = reportService;
    }

    @Operation(summary = "举报分页查询（按状态过滤、按店铺名/举报人搜索）")
    @GetMapping
    public Result<Page<ShopReportView>> page(@RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) String status,
                                             @RequestParam(defaultValue = "1") long page,
                                             @RequestParam(defaultValue = "10") long size) {
        requireAdmin(userRole);
        return Result.ok(reportService.page(keyword, status, page, size));
    }

    @Operation(summary = "审核举报（举报成立 / 驳回，可选强制关店）")
    @PutMapping("/{id}/audit")
    public Result<ShopReportView> audit(@RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                        @RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                        @PathVariable Long id,
                                        @Valid @RequestBody ReportAuditRequest request) {
        requireAdmin(userRole);
        return Result.ok(reportService.audit(id, request.getAction(), request.getNote(),
                request.getForceCloseShop(), userId));
    }

    private void requireAdmin(String userRole) {
        if (!SysUser.ROLE_ADMIN.equals(userRole)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }
}