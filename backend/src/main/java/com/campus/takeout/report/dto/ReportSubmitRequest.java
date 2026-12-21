package com.campus.takeout.report.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 提交店铺举报请求。
 */
@Data
public class ReportSubmitRequest {

    /** 举报类型，见 ShopReport.TYPE_* */
    @NotBlank(message = "请选择举报类型")
    private String type;

    /** 举报原因描述 */
    @NotBlank(message = "请填写举报原因")
    @Size(max = 500, message = "举报原因最多 500 字")
    private String reason;

    /** 举报图片（选填，压缩后的 dataURL 列表） */
    @Size(max = 6, message = "最多上传 6 张图片")
    private List<String> images;
}