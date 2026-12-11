package com.campus.takeout.product.controller;

import com.campus.takeout.common.Result;
import com.campus.takeout.product.entity.Product;
import com.campus.takeout.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 菜品浏览接口（学生端）。完整路径带 context-path，例如 GET /api/shops/1/products。
 * <p>
 * 这两个接口分属 /shops 与 /products 两个前缀，故不在类上声明 @RequestMapping。
 */
@Tag(name = "菜品")
@RestController
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @Operation(summary = "指定店铺在售菜品列表")
    @GetMapping("/shops/{shopId}/products")
    public Result<List<Product>> listByShop(@PathVariable Long shopId,
                                            @RequestParam(required = false) Long categoryId) {
        return Result.ok(productService.listOnShelfByShop(shopId, categoryId));
    }

    @Operation(summary = "菜品详情（仅上架）")
    @GetMapping("/products/{id}")
    public Result<Product> detail(@PathVariable Long id) {
        return Result.ok(productService.getOnShelf(id));
    }
}
