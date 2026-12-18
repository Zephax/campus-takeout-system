package com.campus.takeout.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 商家审核请求体：APPROVED 通过，REJECTED 驳回（驳回时 rejectReason 必填）。
 */
@Data
public class MerchantAuditRequest {

    @NotBlank(message = "审核结果不能为空")
    private String auditStatus;

    /** 驳回原因：REJECTED 时必填，APPROVED 时忽略 */
    @Size(max = 200, message = "驳回原因最长 200 字")
    private String rejectReason;
}