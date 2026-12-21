package com.campus.takeout.order.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.common.Result;
import com.campus.takeout.order.dto.ReviewView;
import com.campus.takeout.order.service.ReviewService;
import com.campus.takeout.security.AuthInterceptor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学生端「我的评价」接口。
 * <p>
 * 评价提交复用订单接口 POST /orders/{id}/review；本控制器仅提供当前用户已提交评价的查询，
 * 供学生端独立评价模块展示（含图片与商家回复）。
 */
@Tag(name = "我的评价")
@RestController
@RequestMapping("/my/reviews")
public class StudentReviewController {

    private final ReviewService reviewService;

    public StudentReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @Operation(summary = "当前用户已提交的评价列表（按订单聚合分页）")
    @GetMapping
    public Result<Page<ReviewView>> list(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                         @RequestParam(defaultValue = "1") long page,
                                         @RequestParam(defaultValue = "10") long size) {
        return Result.ok(reviewService.listMyReviews(userId, page, size));
    }
}