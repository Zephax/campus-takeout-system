package com.campus.takeout.admin.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.admin.entity.AdminOperationLog;
import com.campus.takeout.admin.service.AdminOperationLogService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端 - 操作日志。仅 ADMIN 角色可访问。
 * <p>
 * 登录态由 AuthInterceptor 统一校验，这里只做角色校验；
 * 完整路径带 context-path，例如 GET /api/admin/logs。
 */
@Tag(name = "管理端-操作日志")
@RestController
@RequestMapping("/admin/logs")
public class AdminLogController {

    private final AdminOperationLogService logService;

    public AdminLogController(AdminOperationLogService logService) {
        this.logService = logService;
    }

    @Operation(summary = "操作日志分页查询（按动作过滤）")
    @GetMapping
    public Result<Page<AdminOperationLog>> page(@RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                                @RequestParam(required = false) String action,
                                                @RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size) {
        requireAdmin(userRole);
        return Result.ok(logService.page(action, page, size));
    }

    private void requireAdmin(String userRole) {
        if (!SysUser.ROLE_ADMIN.equals(userRole)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }
}