package com.campus.takeout.merchant.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商家店铺资料页视图：正式资料 + 最新修改申请状态。
 */
@Data
public class MerchantShopProfileView {

    private Long shopId;
    private String shopName;
    private String shopType;
    private String description;
    private String logo;
    private String address;
    private BigDecimal deliveryFee;
    private Boolean deliveryEnabled;
    private Boolean pickupEnabled;

    private String businessStatus;
    private String adminControlStatus;
    private String adminControlReason;

    /** 是否允许提交新的修改申请（无待审核申请、账号启用且审核通过） */
    private Boolean canSubmit;
    private Boolean pending;

    /** 最近一次修改申请（含已通过/已驳回），无申请时为 null */
    private ShopChangeRequestView latestRequest;
}
