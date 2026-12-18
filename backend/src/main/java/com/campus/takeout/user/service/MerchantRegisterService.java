package com.campus.takeout.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.merchant.entity.Merchant;
import com.campus.takeout.merchant.mapper.MerchantMapper;
import com.campus.takeout.user.dto.MerchantRegisterRequest;
import com.campus.takeout.user.dto.UserInfo;
import com.campus.takeout.user.entity.SysUser;
import com.campus.takeout.user.mapper.UserMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 商家注册：创建 role=MERCHANT 的用户，并同步创建 audit_status=PENDING 的商家主体。
 * 与 UserService 解耦，不修改学生注册链路。
 */
@Service
public class MerchantRegisterService {

    /** 无状态、线程安全，可复用单实例 */
    private static final PasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

    private final UserMapper userMapper;
    private final MerchantMapper merchantMapper;

    public MerchantRegisterService(UserMapper userMapper, MerchantMapper merchantMapper) {
        this.userMapper = userMapper;
        this.merchantMapper = merchantMapper;
    }

    /**
     * 商家注册：用户名唯一、密码 BCrypt、role 强制 MERCHANT、状态启用；
     * 商家主体 audit_status 初始为 PENDING，交由管理端审核。
     */
    @Transactional
    public UserInfo register(MerchantRegisterRequest request) {
        String username = request.getUsername().trim();
        Long exists = userMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (exists != null && exists > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "用户名已存在");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(PASSWORD_ENCODER.encode(request.getPassword()));
        user.setNickname(StringUtils.hasText(request.getNickname()) ? request.getNickname().trim() : username);
        user.setPhone(StringUtils.hasText(request.getPhone()) ? request.getPhone().trim() : request.getContactPhone().trim());
        user.setRole(SysUser.ROLE_MERCHANT);
        user.setStatus(SysUser.STATUS_ENABLED);
        // createTime / updateTime 交给数据库默认值，这里保持 null 不被写入

        try {
            userMapper.insert(user);
        } catch (DataIntegrityViolationException e) {
            // 并发下唯一索引兜底（DuplicateKeyException 是其子类）
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "用户名已存在");
        }

        Merchant merchant = new Merchant();
        merchant.setUserId(user.getId());
        merchant.setMerchantName(request.getMerchantName().trim());
        merchant.setContactPhone(request.getContactPhone().trim());
        merchant.setAuditStatus(Merchant.AUDIT_PENDING);
        merchantMapper.insert(merchant);

        return UserInfo.from(user);
    }
}