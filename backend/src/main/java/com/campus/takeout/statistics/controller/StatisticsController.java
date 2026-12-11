package com.campus.takeout.statistics.controller;

import com.campus.takeout.common.Result;
import com.campus.takeout.security.AuthInterceptor;
import com.campus.takeout.statistics.dto.HotProduct;
import com.campus.takeout.statistics.dto.MerchantOverview;
import com.campus.takeout.statistics.dto.SalesPoint;
import com.campus.takeout.statistics.service.StatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商家经营统计接口。完整路径带 context-path，例如 GET /api/merchant/statistics/overview。
 * <p>
 * 商家身份取自 JWT，Service 内校验 merchant 主体并按 merchant → shop 过滤订单。
 */
@Tag(name = "经营统计")
@RestController
@RequestMapping("/merchant/statistics")
public class StatisticsController {

    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @Operation(summary = "经营概览（今日销售额/订单量/待接单/热销菜品）")
    @GetMapping("/overview")
    public Result<MerchantOverview> overview(
            @RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId) {
        return Result.ok(statisticsService.overview(userId));
    }

    @Operation(summary = "近 N 天销售趋势（默认 7 天，最多 30 天）")
    @GetMapping("/sales")
    public Result<List<SalesPoint>> sales(
            @RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
            @RequestParam(defaultValue = "7") Integer days) {
        return Result.ok(statisticsService.sales(userId, days));
    }

    @Operation(summary = "热销菜品 TopN（默认 5 条，最多 20 条）")
    @GetMapping("/products")
    public Result<List<HotProduct>> products(
            @RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
            @RequestParam(defaultValue = "5") Integer limit) {
        return Result.ok(statisticsService.products(userId, limit));
    }
}
