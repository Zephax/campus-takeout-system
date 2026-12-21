package com.campus.takeout.merchant.dto;

import lombok.Data;

/**
 * 商家入驻/开店引导状态视图。
 */
@Data
public class MerchantOnboardingView {

    public static final String STATE_DISABLED = "DISABLED";
    public static final String STATE_PENDING_AUDIT = "PENDING_AUDIT";
    public static final String STATE_REJECTED = "REJECTED";
    public static final String STATE_NO_SHOP = "NO_SHOP";
    public static final String STATE_SHOP_READY = "SHOP_READY";

    /** DISABLED / PENDING_AUDIT / REJECTED / NO_SHOP / SHOP_READY */
    private String state;

    private Long userId;
    private String username;
    private Boolean accountEnabled;

    private Long merchantId;
    private String merchantName;
    private String contactPhone;
    /** PENDING / APPROVED / REJECTED；未提交商家资料时为 null */
    private String auditStatus;
    private String rejectReason;

    private Long shopId;
    private String shopName;
    private String businessStatus;
    private String adminControlStatus;
    private String adminControlReason;
}
