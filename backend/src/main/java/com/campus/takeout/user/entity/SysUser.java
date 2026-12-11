package com.campus.takeout.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户表实体（学生 / 商家 / 管理员统一存放，用 role 区分）。
 * 对应 docs/database.sql 的 sys_user。
 */
@Data
@TableName("sys_user")
public class SysUser {

    public static final String ROLE_STUDENT = "STUDENT";
    public static final String ROLE_MERCHANT = "MERCHANT";
    public static final String ROLE_ADMIN = "ADMIN";

    /** 状态：1 启用 */
    public static final int STATUS_ENABLED = 1;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    /** BCrypt 密文，任何接口都不允许返回给前端 */
    @JsonIgnore
    private String password;

    private String nickname;

    private String phone;

    /** STUDENT / MERCHANT / ADMIN */
    private String role;

    /** 1 启用 0 停用 */
    private Integer status;

    /** 由数据库默认值填充，代码不写入 */
    private LocalDateTime createTime;

    /** 由数据库 ON UPDATE 维护，代码不写入 */
    private LocalDateTime updateTime;
}
