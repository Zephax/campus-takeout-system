package com.campus.takeout.order.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.common.Result;
import com.campus.takeout.order.dto.OrderDetail;
import com.campus.takeout.order.dto.RejectOrderRequest;
import com.campus.takeout.order.service.MerchantOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商家端订单管理接口。
 * <p>
 * 商家身份由 JWT 过滤器写入的 userId 提供，Service 层据此做商家 -> 店铺 -> 订单的归属校验。
 */
@Tag(name = "商家订单")
@RestController
@RequestMapping("/merchant/orders")
public class MerchantOrderController {

    private final MerchantOrderService merchantOrderService;

    public MerchantOrderController(MerchantOrderService merchantOrderService) {
        this.merchantOrderService = merchantOrderService;
    }

    @Operation(summary = "商家订单列表")
    @GetMapping
    public Result<Page<OrderDetail>> list(@RequestAttribute Long userId,
                                          @RequestParam(required = false) String status,
                                          @RequestParam(defaultValue = "1") long page,
                                          @RequestParam(defaultValue = "10") long size) {
        return Result.ok(merchantOrderService.list(userId, status, page, size));
    }

    @Operation(summary = "接单")
    @PostMapping("/{id}/accept")
    public Result<OrderDetail> accept(@RequestAttribute Long userId, @PathVariable Long id) {
        return Result.ok(merchantOrderService.accept(userId, id));
    }

    @Operation(summary = "拒单")
    @PostMapping("/{id}/reject")
    public Result<OrderDetail> reject(@RequestAttribute Long userId, @PathVariable Long id,
                                      @RequestBody(required = false) RejectOrderRequest request) {
        return Result.ok(merchantOrderService.reject(userId, id,
                request == null ? null : request.getReason()));
    }

    @Operation(summary = "开始制作")
    @PostMapping("/{id}/prepare")
    public Result<OrderDetail> prepare(@RequestAttribute Long userId, @PathVariable Long id) {
        return Result.ok(merchantOrderService.prepare(userId, id));
    }

    @Operation(summary = "完成订单")
    @PostMapping("/{id}/complete")
    public Result<OrderDetail> complete(@RequestAttribute Long userId, @PathVariable Long id) {
        return Result.ok(merchantOrderService.complete(userId, id));
    }
}