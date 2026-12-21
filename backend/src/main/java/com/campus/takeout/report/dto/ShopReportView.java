package com.campus.takeout.report.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 店铺举报视图（含店铺 / 举报人 / 处理人冗余信息，供学生端与管理端展示）。
 */
@Data
public class ShopReportView {

    private Long id;

    private Long shopId;

    private String shopName;

    private String shopLogo;

    private String shopAddress;

    private Long reporterId;

    private String reporterName;

    /** 举报类型 */
    private String type;

    /** 举报原因描述 */
    private String reason;

    /** 举报图片（dataURL 列表） */
    private List<String> images;

    /** 审核状态 PENDING / HANDLED / DISMISSED */
    private String status;

    private Long handlerId;

    private String handlerName;

    private String handleNote;

    private LocalDateTime handleTime;

    private LocalDateTime createTime;
}