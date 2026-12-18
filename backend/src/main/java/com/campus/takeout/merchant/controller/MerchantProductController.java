package com.campus.takeout.merchant.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.common.Result;
import com.campus.takeout.merchant.dto.ProductSaveRequest;
import com.campus.takeout.merchant.dto.ProductStatusRequest;
import com.campus.takeout.merchant.service.MerchantProductService;
import com.campus.takeout.product.entity.Product;
import com.campus.takeout.security.AuthInterceptor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商家端 - 菜品管理。
 * <p>
 * 登录态由 AuthInterceptor 统一校验；商家身份与店铺归属由服务层
 * 按 userId → merchant → shop 解析，不信任前端传参。
 * 完整路径带 context-path，例如 GET /api/merchant/products。
 */
@Tag(name = "商家端-菜品管理")
@RestController
@RequestMapping("/merchant/products")
public class MerchantProductController {

    private final MerchantProductService merchantProductService;

    public MerchantProductController(MerchantProductService merchantProductService) {
        this.merchantProductService = merchantProductService;
    }

    @Operation(summary = "当前商家菜品分页查询（名称关键字/上下架状态过滤）")
    @GetMapping
    public Result<Page<Product>> page(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                      @RequestParam(required = false) String keyword,
                                      @RequestParam(required = false) Integer status,
                                      @RequestParam(defaultValue = "1") long page,
                                      @RequestParam(defaultValue = "10") long size) {
        return Result.ok(merchantProductService.page(userId, keyword, status, page, size));
    }

    @Operation(summary = "新增菜品")
    @PostMapping
    public Result<Product> create(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                  @Valid @RequestBody ProductSaveRequest request) {
        return Result.ok(merchantProductService.create(userId, request));
    }

    @Operation(summary = "修改菜品")
    @PutMapping("/{id}")
    public Result<Product> update(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                  @PathVariable Long id,
                                  @Valid @RequestBody ProductSaveRequest request) {
        return Result.ok(merchantProductService.update(userId, id, request));
    }

    @Operation(summary = "菜品上下架（1 上架 / 0 下架）")
    @PutMapping("/{id}/status")
    public Result<Product> updateStatus(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                        @PathVariable Long id,
                                        @Valid @RequestBody ProductStatusRequest request) {
        return Result.ok(merchantProductService.updateStatus(userId, id, request.getStatus()));
    }

    @Operation(summary = "删除菜品（物理删除，历史订单不受影响）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                               @PathVariable Long id) {
        merchantProductService.delete(userId, id);
        return Result.ok();
    }
}