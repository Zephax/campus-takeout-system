package com.campus.takeout.cart.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 添加购物车商品请求体。店铺由菜品反查，不接受前端传入店铺 id。
 */
@Data
public class AddCartItemRequest {

    @NotNull(message = "菜品不能为空")
    private Long productId;

    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少为 1")
    @Max(value = 99, message = "单个菜品最多 99 份")
    private Integer quantity;
}
