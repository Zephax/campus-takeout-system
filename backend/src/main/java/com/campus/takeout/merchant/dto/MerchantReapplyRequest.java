package com.campus.takeout.merchant.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 入驻申请被驳回后的重新提交请求；名称与联系电话可选，传入时更新。
 */
@Data
public class MerchantReapplyRequest {

    @Size(max = 100, message = "商家名称最长 100 个字符")
    private String merchantName;

    @Size(max = 20, message = "联系电话最长 20 个字符")
    private String contactPhone;
}
