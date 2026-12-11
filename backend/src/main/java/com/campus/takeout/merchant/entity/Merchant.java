package com.campus.takeout.merchant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商家主体实体。对应 docs/database.sql 的 merchant。
 */
@Data
@TableName("merchant")
public class Merchant {

    public static final String AUDIT_PENDING = "PENDING";
    public static final String AUDIT_APPROVED = "APPROVED";
    public static final String AUDIT_REJECTED = "REJECTED";

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联 sys_user.id */
    private Long userId;

    private String merchantName;

    private String contactPhone;

    /** PENDING / APPROVED / REJECTED */
    private String auditStatus;

    /** 最近一次驳回原因；通过审核时置 NULL */
    private String rejectReason;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}