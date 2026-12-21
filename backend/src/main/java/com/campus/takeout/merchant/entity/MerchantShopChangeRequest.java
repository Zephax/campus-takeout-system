package com.campus.takeout.merchant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商家店铺资料修改申请。对应 merchant_shop_change_request 表。
 */
@Data
@TableName("merchant_shop_change_request")
public class MerchantShopChangeRequest {

    public static final String AUDIT_PENDING = "PENDING";
    public static final String AUDIT_APPROVED = "APPROVED";
    public static final String AUDIT_REJECTED = "REJECTED";

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long merchantId;

    private Long shopId;

    /** 提交时的店铺资料快照 JSON */
    private String oldData;

    /** 申请修改后的资料 JSON */
    private String newData;

    private String auditStatus;

    private String rejectReason;

    private Long auditorId;

    private LocalDateTime auditTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
