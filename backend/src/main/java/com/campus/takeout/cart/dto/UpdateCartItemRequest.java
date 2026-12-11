package com.campus.takeout.cart.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 修改购物车商品数量请求体。数量为最终数量，不是增量；删除请调用 DELETE 接口。
 */
@Data
public class UpdateCartItemRequest {

    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少为 1")
    @Max(value = 99, message = "单个菜品最多 99 份")
    private Integer quantity;
}
