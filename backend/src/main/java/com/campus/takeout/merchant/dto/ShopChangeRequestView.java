package com.campus.takeout.merchant.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 店铺资料修改申请视图（商家端与管理端共用基础字段）。
 */
@Data
public class ShopChangeRequestView {

    private Long id;
    private Long merchantId;
    private Long shopId;
    private String auditStatus;
    private String rejectReason;
    private Long auditorId;
    private LocalDateTime auditTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    private ShopProfileSnapshot oldData;
    private ShopProfileSnapshot newData;
    private List<ShopChangeField> changedFields;
}
