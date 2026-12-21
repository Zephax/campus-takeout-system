package com.campus.takeout.favorite.controller;

import com.campus.takeout.common.Result;
import com.campus.takeout.favorite.dto.FavoriteIdsView;
import com.campus.takeout.favorite.dto.FavoriteItemView;
import com.campus.takeout.favorite.dto.FavoriteToggleRequest;
import com.campus.takeout.favorite.dto.FavoriteToggleResult;
import com.campus.takeout.favorite.service.FavoriteService;
import com.campus.takeout.security.AuthInterceptor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 收藏接口。用户身份取自鉴权拦截器解析的 JWT，不接受前端传入 userId。
 * 完整路径带 context-path，例如 GET /api/favorites。
 */
@Tag(name = "收藏")
@RestController
@RequestMapping("/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @Operation(summary = "查询当前用户收藏列表")
    @GetMapping
    public Result<List<FavoriteItemView>> list(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId) {
        return Result.ok(favoriteService.list(userId));
    }

    @Operation(summary = "查询当前用户已收藏的店铺/菜品 id 集合")
    @GetMapping("/ids")
    public Result<FavoriteIdsView> ids(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId) {
        return Result.ok(favoriteService.ids(userId));
    }

    @Operation(summary = "收藏/取消收藏（切换）")
    @PostMapping("/toggle")
    public Result<FavoriteToggleResult> toggle(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                               @Valid @RequestBody FavoriteToggleRequest request) {
        return Result.ok(favoriteService.toggle(userId, request));
    }
}