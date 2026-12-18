package com.campus.takeout.merchant.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 商家开关店铺请求体：OPEN 开店，CLOSED 打烊。
 */
@Data
public class ShopStatusRequest {

    @NotBlank(message = "营业状态不能为空")
    private String businessStatus;
}