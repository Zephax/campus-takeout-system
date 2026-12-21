package com.campus.takeout.order.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.common.Result;
import com.campus.takeout.order.dto.ReviewView;
import com.campus.takeout.order.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 店铺评价浏览接口（学生端）。完整路径带 context-path，例如 GET /api/shops/{shopId}/reviews。
 */
@Tag(name = "店铺评价")
@RestController
@RequestMapping("/shops")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @Operation(summary = "店铺评价列表（按订单聚合分页）")
    @GetMapping("/{shopId}/reviews")
    public Result<Page<ReviewView>> list(@PathVariable Long shopId,
                                         @RequestParam(defaultValue = "1") long page,
                                         @RequestParam(defaultValue = "10") long size) {
        return Result.ok(reviewService.listShopReviews(shopId, page, size));
    }
}