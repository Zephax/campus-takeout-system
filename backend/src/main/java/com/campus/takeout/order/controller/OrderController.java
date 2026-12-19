package com.campus.takeout.order.controller;

import com.campus.takeout.common.Result;
import com.campus.takeout.order.dto.CreateOrderRequest;
import com.campus.takeout.order.dto.OrderDetail;
import com.campus.takeout.order.dto.ReviewRequest;
import com.campus.takeout.order.service.OrderService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学生端订单接口。用户身份取自 JWT，订单归属由 Service 校验。
 * 完整路径带 context-path，例如 POST /api/orders。
 */
@Tag(name = "订单")
@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @Operation(summary = "创建订单（读取当前用户在该店铺的购物车）")
    @PostMapping
    public Result<OrderDetail> create(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                      @Valid @RequestBody CreateOrderRequest request) {
        return Result.ok(orderService.create(userId, request));
    }

    @Operation(summary = "当前用户订单列表")
    @GetMapping
    public Result<List<OrderDetail>> list(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId) {
        return Result.ok(orderService.list(userId));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{id}")
    public Result<OrderDetail> detail(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                      @PathVariable Long id) {
        return Result.ok(orderService.detail(userId, id));
    }

    @Operation(summary = "取消待支付订单")
    @PostMapping("/{id}/cancel")
    public Result<OrderDetail> cancel(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                      @PathVariable Long id) {
        return Result.ok(orderService.cancel(userId, id));
    }

    @Operation(summary = "模拟支付")
    @PostMapping("/{id}/pay")
    public Result<OrderDetail> pay(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                   @PathVariable Long id) {
        return Result.ok(orderService.pay(userId, id));
    }

    @Operation(summary = "确认订单完成（仅已完成订单，幂等）")
    @PostMapping("/{id}/confirm")
    public Result<OrderDetail> confirm(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                       @PathVariable Long id) {
        return Result.ok(orderService.confirm(userId, id));
    }

    @Operation(summary = "提交订单评价（按菜品逐项评分，每单一次）")
    @PostMapping("/{id}/review")
    public Result<OrderDetail> review(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                      @PathVariable Long id,
                                      @Valid @RequestBody ReviewRequest request) {
        return Result.ok(orderService.review(userId, id, request));
    }
}
