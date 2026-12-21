package com.campus.takeout.order.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.common.Result;
import com.campus.takeout.order.dto.ReplyReviewRequest;
import com.campus.takeout.order.dto.ReviewView;
import com.campus.takeout.order.service.ReviewService;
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
 * 商家端评价管理接口。
 * <p>
 * 商家身份由 JWT 过滤器写入的 userId 提供，Service 层据此做商家 -> 店铺 -> 订单的归属校验。
 */
@Tag(name = "商家评价")
@RestController
@RequestMapping("/merchant/reviews")
public class MerchantReviewController {

    private final ReviewService reviewService;

    public MerchantReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @Operation(summary = "商家评价列表")
    @GetMapping
    public Result<Page<ReviewView>> list(@RequestAttribute Long userId,
                                         @RequestParam(defaultValue = "1") long page,
                                         @RequestParam(defaultValue = "10") long size) {
        return Result.ok(reviewService.listMerchantReviews(userId, page, size));
    }

    @Operation(summary = "回复评价")
    @PostMapping("/{orderId}/reply")
    public Result<ReviewView> reply(@RequestAttribute Long userId,
                                    @PathVariable Long orderId,
                                    @Valid @RequestBody ReplyReviewRequest request) {
        return Result.ok(reviewService.reply(userId, orderId, request.getReply()));
    }
}