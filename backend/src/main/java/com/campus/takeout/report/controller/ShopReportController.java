package com.campus.takeout.report.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.common.Result;
import com.campus.takeout.report.dto.ReportSubmitRequest;
import com.campus.takeout.report.dto.ShopReportView;
import com.campus.takeout.report.service.ShopReportService;
import com.campus.takeout.security.AuthInterceptor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 店铺举报接口（学生端）。用户身份取自 JWT，举报归属由 Service 校验。
 * 完整路径带 context-path，例如 POST /api/shops/{shopId}/report。
 */
@Tag(name = "店铺举报")
@RestController
public class ShopReportController {

    private final ShopReportService reportService;

    public ShopReportController(ShopReportService reportService) {
        this.reportService = reportService;
    }

    @Operation(summary = "提交店铺举报")
    @PostMapping("/shops/{shopId}/report")
    public Result<ShopReportView> submit(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                         @PathVariable Long shopId,
                                         @Valid @RequestBody ReportSubmitRequest request) {
        return Result.ok(reportService.submit(userId, shopId, request));
    }

    @Operation(summary = "我的举报记录")
    @GetMapping("/my/reports")
    public Result<Page<ShopReportView>> myReports(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                                  @RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "10") long size) {
        return Result.ok(reportService.myReports(userId, page, size));
    }
}