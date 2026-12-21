package com.campus.takeout.favorite.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 收藏/取消收藏请求体。用户身份由 Controller 从 JWT 取，不接受前端传入 userId。
 */
@Data
public class FavoriteToggleRequest {

    /** SHOP / PRODUCT */
    @NotBlank(message = "收藏类型不能为空")
    private String targetType;

    @NotNull(message = "收藏目标不能为空")
    private Long targetId;
}