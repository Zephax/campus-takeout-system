package com.campus.takeout.user.dto;

import com.campus.takeout.user.entity.SysUser;
import lombok.Data;

/**
 * 对外暴露的用户信息（不含密码）。
 */
@Data
public class UserInfo {

    private Long id;
    private String username;
    private String nickname;
    private String phone;
    private String role;

    public static UserInfo from(SysUser user) {
        UserInfo info = new UserInfo();
        info.setId(user.getId());
        info.setUsername(user.getUsername());
        info.setNickname(user.getNickname());
        info.setPhone(user.getPhone());
        info.setRole(user.getRole());
        return info;
    }
}
