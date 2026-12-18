package com.campus.takeout.admin.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 店铺营业状态请求体：OPEN 开店，CLOSED 打烊。
 */
@Data
public class ShopStatusRequest {

    @NotBlank(message = "营业状态不能为空")
    private String businessStatus;
}
