package com.campus.takeout.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.security.JwtUtil;
import com.campus.takeout.user.dto.LoginRequest;
import com.campus.takeout.user.dto.LoginResponse;
import com.campus.takeout.user.dto.RegisterRequest;
import com.campus.takeout.user.dto.UserInfo;
import com.campus.takeout.user.entity.SysUser;
import com.campus.takeout.user.mapper.UserMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 用户业务：注册、登录、查询当前用户。
 * 密码只存 BCrypt 密文，明文永不落库、不返回。
 */
@Service
public class UserService {

    /** 无状态、线程安全，可复用单实例 */
    private static final PasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;

    public UserService(UserMapper userMapper, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
    }

    /**
     * 学生注册：role 固定 STUDENT，不接受外部传入。
     */
    public UserInfo register(RegisterRequest request) {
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
        user.setPhone(StringUtils.hasText(request.getPhone()) ? request.getPhone().trim() : null);
        user.setRole(SysUser.ROLE_STUDENT);
        user.setStatus(SysUser.STATUS_ENABLED);
        // createTime / updateTime 交给数据库默认值，这里保持 null 不被写入

        userMapper.insert(user);
        return UserInfo.from(user);
    }

    /**
     * 登录：校验密码与账号状态，签发 JWT。
     * 用户名不存在与密码错误返回同一提示，避免账号枚举。
     */
    public LoginResponse login(LoginRequest request) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.getUsername().trim()));

        if (user == null || !PASSWORD_ENCODER.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != SysUser.STATUS_ENABLED) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "账号已停用，请联系管理员");
        }

        String token = jwtUtil.generateToken(user.getId(), user.getRole());
        return new LoginResponse(token, UserInfo.from(user));
    }

    /**
     * 查询当前登录用户信息（userId 由鉴权拦截器解析后传入）。
     */
    public UserInfo getInfo(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "用户不存在或已被删除");
        }
        if (user.getStatus() == null || user.getStatus() != SysUser.STATUS_ENABLED) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "账号已停用，请联系管理员");
        }
        return UserInfo.from(user);
    }
}
