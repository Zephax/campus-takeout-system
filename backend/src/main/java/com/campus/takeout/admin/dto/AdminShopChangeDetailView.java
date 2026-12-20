package com.campus.takeout.admin.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理端店铺资料修改申请详情（含完整前后快照）。
 */
@Data
public class AdminShopChangeDetailView {

    private Long id;
    private Long merchantId;
    private String merchantName;
    private String contactPhone;
    private Long shopId;
    private String shopName;
    private String businessStatus;
    private String adminControlStatus;
    private String adminControlReason;

    private String auditStatus;
    private String rejectReason;
    private Long auditorId;
    private String auditorName;
    private LocalDateTime auditTime;
    private LocalDateTime createTime;

    private com.campus.takeout.merchant.dto.ShopProfileSnapshot oldData;
    private com.campus.takeout.merchant.dto.ShopProfileSnapshot newData;
    private java.util.List<com.campus.takeout.merchant.dto.ShopChangeField> changedFields;
}
