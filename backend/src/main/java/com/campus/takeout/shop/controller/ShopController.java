package com.campus.takeout.shop.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.common.Result;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.service.ShopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 店铺浏览接口（学生端）。完整路径带 context-path，例如 GET /api/shops。
 */
@Tag(name = "店铺")
@RestController
@RequestMapping("/shops")
public class ShopController {

    private final ShopService shopService;

    public ShopController(ShopService shopService) {
        this.shopService = shopService;
    }

    @Operation(summary = "店铺列表（分页）")
    @GetMapping
    public Result<Page<Shop>> list(@RequestParam(defaultValue = "1") long page,
                                   @RequestParam(defaultValue = "10") long size) {
        return Result.ok(shopService.page(page, size));
    }

    @Operation(summary = "店铺详情")
    @GetMapping("/{id}")
    public Result<Shop> detail(@PathVariable Long id) {
        return Result.ok(shopService.getById(id));
    }
}
