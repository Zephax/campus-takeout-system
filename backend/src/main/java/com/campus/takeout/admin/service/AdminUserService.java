package com.campus.takeout.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.admin.entity.AdminOperationLog;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.user.entity.SysUser;
import com.campus.takeout.user.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 管理端用户管理：分页查询与启停用。
 */
@Service
public class AdminUserService {

    /** 单页上限，防止前端传 size=999999 拖垮数据库 */
    private static final long MAX_PAGE_SIZE = 50;

    private final UserMapper userMapper;
    private final AdminOperationLogService logService;

    public AdminUserService(UserMapper userMapper, AdminOperationLogService logService) {
        this.userMapper = userMapper;
        this.logService = logService;
    }

    /**
     * 分页查询用户，支持账号/昵称/手机号关键字、角色与状态过滤，按 id 倒序。
     * 返回 MyBatis-Plus 的 Page，序列化后含 records / total / current / size / pages。
     */
    public Page<SysUser> page(String keyword, String role, Integer status, long page, long size) {
        long current = page < 1 ? 1 : page;
        long pageSize = size < 1 ? 10 : Math.min(size, MAX_PAGE_SIZE);
        String kw = keyword == null ? null : keyword.trim();

        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .and(StringUtils.hasText(kw), w -> w.like(SysUser::getUsername, kw)
                        .or().like(SysUser::getNickname, kw)
                        .or().like(SysUser::getPhone, kw))
                .eq(StringUtils.hasText(role), SysUser::getRole, role)
                .eq(status != null, SysUser::getStatus, status)
                .orderByDesc(SysUser::getId);

        return userMapper.selectPage(new Page<>(current, pageSize), wrapper);
    }

    /**
     * 启停用账号。管理员账号不允许停用，避免把平台管理权限一并锁死。
     * 采用「读取旧值 → 条件 UPDATE」防并发：状态被他人改过时返回 400；
     * 目标值与当前值相同时幂等返回当前数据。
     */
    public SysUser updateStatus(Long id, Integer status, Long operatorId) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if (SysUser.ROLE_ADMIN.equals(user.getRole())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "管理员账号不允许停用");
        }
        if (user.getStatus() != null && user.getStatus().equals(status)) {
            return user;
        }

        int rows = userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, id)
                .eq(SysUser::getStatus, user.getStatus())
                .set(SysUser::getStatus, status));
        if (rows == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "用户状态已变更，请刷新后重试");
        }
        user.setStatus(status);

        logService.record(operatorId, AdminOperationLog.ACTION_USER_STATUS, AdminOperationLog.TARGET_USER, id,
                SysUser.STATUS_ENABLED == status ? "启用账号" : "停用账号");
        return user;
    }
}