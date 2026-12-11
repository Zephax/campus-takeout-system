package com.campus.takeout.admin.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.admin.dto.UserStatusRequest;
import com.campus.takeout.admin.service.AdminUserService;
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
 * 管理端 - 用户管理。仅 ADMIN 角色可访问。
 * <p>
 * 登录态由 AuthInterceptor 统一校验，这里只做角色校验；
 * 完整路径带 context-path，例如 GET /api/admin/users。
 */
@Tag(name = "管理端-用户")
@RestController
@RequestMapping("/admin/users")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @Operation(summary = "用户分页查询（账号/昵称/手机号关键字，角色与状态过滤）")
    @GetMapping
    public Result<Page<SysUser>> page(@RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                      @RequestParam(required = false) String keyword,
                                      @RequestParam(required = false) String role,
                                      @RequestParam(required = false) Integer status,
                                      @RequestParam(defaultValue = "1") long page,
                                      @RequestParam(defaultValue = "10") long size) {
        requireAdmin(userRole);
        return Result.ok(adminUserService.page(keyword, role, status, page, size));
    }

    @Operation(summary = "启用/停用账号")
    @PutMapping("/{id}/status")
    public Result<SysUser> updateStatus(@RequestAttribute(AuthInterceptor.ATTR_USER_ROLE) String userRole,
                                        @RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long operatorId,
                                        @PathVariable Long id,
                                        @Valid @RequestBody UserStatusRequest request) {
        requireAdmin(userRole);
        return Result.ok(adminUserService.updateStatus(id, request.getStatus(), operatorId));
    }

    private void requireAdmin(String userRole) {
        if (!SysUser.ROLE_ADMIN.equals(userRole)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }
}