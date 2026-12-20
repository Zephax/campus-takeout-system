package com.campus.takeout.merchant.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 商家创建店铺请求体。
 * <p>
 * deliveryFee 可选，空时后端默认 3.00 元；
 * deliveryEnabled / pickupEnabled 可选，空时默认为 true。
 * </p>
 */
@Data
public class CreateShopRequest {

    @NotBlank(message = "店铺名称不能为空")
    @Size(max = 100, message = "店铺名称最长 100 个字符")
    private String shopName;

    /** 店铺类型编码，见 MenuTemplate；未知编码由业务层返回 400 */
    @NotBlank(message = "店铺类型不能为空")
    private String shopType;

    @Size(max = 500, message = "店铺简介最长 500 个字符")
    private String description;

    @Size(max = 4000000, message = "店铺 Logo 图片过大")
    private String logo;

    @NotBlank(message = "店铺地址不能为空")
    @Size(max = 255, message = "店铺地址最长 255 个字符")
    private String address;

    @DecimalMin(value = "0.00", message = "配送费不能低于 0 元")
    @DecimalMax(value = "20.00", message = "配送费不能超过 20 元")
    private BigDecimal deliveryFee;

    /** 是否支持配送，默认 true */
    private Boolean deliveryEnabled;

    /** 是否支持到店自取，默认 true */
    private Boolean pickupEnabled;
}