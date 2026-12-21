package com.campus.takeout.merchant.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 商家提交店铺资料修改申请请求体。
 */
@Data
public class ShopProfileUpdateRequest {

    @NotBlank(message = "店铺名称不能为空")
    @Size(max = 100, message = "店铺名称最长 100 个字符")
    private String shopName;

    @Size(max = 500, message = "店铺简介最长 500 个字符")
    private String description;

    @Size(max = 4000000, message = "店铺 Logo 图片过大")
    private String logo;

    @NotBlank(message = "店铺地址不能为空")
    @Size(max = 255, message = "店铺地址最长 255 个字符")
    private String address;

    @NotNull(message = "配送费不能为空")
    @DecimalMin(value = "0.00", message = "配送费不能低于 0 元")
    @DecimalMax(value = "20.00", message = "配送费不能超过 20 元")
    private BigDecimal deliveryFee;

    @NotNull(message = "请选择是否支持商家配送")
    private Boolean deliveryEnabled;

    @NotNull(message = "请选择是否支持到店自取")
    private Boolean pickupEnabled;
}
