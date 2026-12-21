package com.campus.takeout.report.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理员审核举报请求。
 */
@Data
public class ReportAuditRequest {

    /** 处理结果：HANDLED（举报成立）/ DISMISSED（驳回） */
    @NotBlank(message = "处理结果不能为空")
    private String action;

    /** 处理说明（驳回时必填） */
    @Size(max = 200, message = "处理说明最多 200 字")
    private String note;

    /** 举报成立时是否同时强制关闭店铺（可选，默认 false） */
    private Boolean forceCloseShop;
}