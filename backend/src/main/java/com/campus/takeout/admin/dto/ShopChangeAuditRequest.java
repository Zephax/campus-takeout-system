package com.campus.takeout.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 店铺资料修改审核请求体。
 */
@Data
public class ShopChangeAuditRequest {

    @NotBlank(message = "审核结果不能为空")
    private String auditStatus;

    @Size(max = 500, message = "驳回原因最长 500 字")
    private String rejectReason;
}
