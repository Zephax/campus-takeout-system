package com.campus.takeout.admin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理端操作日志实体。
 * 对应 docs/migrations/2026-12-11-admin-console.sql 的 admin_operation_log 表。
 */
@Data
@TableName("admin_operation_log")
public class AdminOperationLog {

    /** 动作：用户启停用 */
    public static final String ACTION_USER_STATUS = "USER_STATUS";
    /** 动作：商家审核 */
    public static final String ACTION_AUDIT_MERCHANT = "AUDIT_MERCHANT";
    /** 动作：营业状态控制 */
    public static final String ACTION_SHOP_STATUS = "SHOP_STATUS";

    /** 对象类型：用户 */
    public static final String TARGET_USER = "USER";
    /** 对象类型：商家 */
    public static final String TARGET_MERCHANT = "MERCHANT";

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 操作人 sys_user.id */
    private Long operatorId;

    /** USER_STATUS / AUDIT_MERCHANT / SHOP_STATUS */
    private String action;

    /** USER / MERCHANT */
    private String targetType;

    private Long targetId;

    /** 操作详情，如 驳回：证照信息不完整 */
    private String detail;

    private LocalDateTime createTime;
}