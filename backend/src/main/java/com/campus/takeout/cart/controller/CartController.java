package com.campus.takeout.cart.controller;

import com.campus.takeout.cart.dto.AddCartItemRequest;
import com.campus.takeout.cart.dto.CartView;
import com.campus.takeout.cart.dto.UpdateCartItemRequest;
import com.campus.takeout.cart.service.CartService;
import com.campus.takeout.common.Result;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 购物车接口。用户身份取自鉴权拦截器解析的 JWT，不接受前端传入 userId。
 * 完整路径带 context-path，例如 GET /api/cart。
 */
@Tag(name = "购物车")
@RestController
@RequestMapping("/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @Operation(summary = "查询当前用户购物车（按店铺分组）")
    @GetMapping
    public Result<List<CartView>> list(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId) {
        return Result.ok(cartService.list(userId));
    }

    @Operation(summary = "添加购物车商品")
    @PostMapping("/items")
    public Result<CartView> addItem(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                    @Valid @RequestBody AddCartItemRequest request) {
        return Result.ok(cartService.addItem(userId, request));
    }

    @Operation(summary = "修改购物车商品数量")
    @PutMapping("/items/{id}")
    public Result<CartView> updateItem(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                       @PathVariable Long id,
                                       @Valid @RequestBody UpdateCartItemRequest request) {
        return Result.ok(cartService.updateItem(userId, id, request));
    }

    @Operation(summary = "删除购物车商品")
    @DeleteMapping("/items/{id}")
    public Result<CartView> deleteItem(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                       @PathVariable Long id) {
        return Result.ok(cartService.deleteItem(userId, id));
    }
}
