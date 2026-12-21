package com.campus.takeout.admin.dto;

import com.campus.takeout.merchant.dto.ShopChangeField;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 管理端店铺资料修改申请列表项。
 */
@Data
public class AdminShopChangeRequestView {

    private Long id;
    private Long merchantId;
    private String merchantName;
    private String contactPhone;
    private Long shopId;
    private String shopName;
    private String auditStatus;
    private String rejectReason;
    private List<ShopChangeField> changedFields;
    private LocalDateTime createTime;
    private LocalDateTime auditTime;
}
