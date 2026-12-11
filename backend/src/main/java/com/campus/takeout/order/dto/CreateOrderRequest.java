package com.campus.takeout.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 创建订单请求体。
 * <p>
 * 菜品明细不从前端接收，而是读取当前用户在该店铺的购物车；
 * 金额、配送费、库存全部由后端按数据库计算，请求体中不存在任何价格字段。
 */
@Data
public class CreateOrderRequest {

    @NotNull(message = "店铺不能为空")
    private Long shopId;

    @NotBlank(message = "配送方式不能为空")
    @Pattern(regexp = "^(DELIVERY|PICKUP)$", message = "配送方式仅支持 DELIVERY 或 PICKUP")
    private String deliveryType;

    /** 配送方式为 DELIVERY 时必填，由业务层校验 */
    @Size(max = 255, message = "配送地址最长 255 个字符")
    private String address;

    @Size(max = 255, message = "备注最长 255 个字符")
    private String remark;
}
