package com.campus.takeout.merchant.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 商家编辑店铺基本资料请求体。
 * <p>
 * deliveryFee / deliveryEnabled / pickupEnabled 可选，空时保留原值；
 * 配送与自取至少保留一种，由业务层校验。
 * </p>
 */
@Data
public class ShopUpdateRequest {

    @NotBlank(message = "店铺名称不能为空")
    @Size(max = 100, message = "店铺名称最长 100 个字符")
    private String shopName;

    @Size(max = 500, message = "店铺简介最长 500 个字符")
    private String description;

    @NotBlank(message = "店铺地址不能为空")
    @Size(max = 255, message = "店铺地址最长 255 个字符")
    private String address;

    @DecimalMin(value = "0.00", message = "配送费不能低于 0 元")
    @DecimalMax(value = "20.00", message = "配送费不能超过 20 元")
    private BigDecimal deliveryFee;

    /** 是否支持商家配送，空时保留原值 */
    private Boolean deliveryEnabled;

    /** 是否支持到店自取，空时保留原值 */
    private Boolean pickupEnabled;
}