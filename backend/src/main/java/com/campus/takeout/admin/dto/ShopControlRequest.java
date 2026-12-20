package com.campus.takeout.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理员对店铺的强制管控请求：action = FORCE_CLOSE / RELEASE。
 */
@Data
public class ShopControlRequest {

    @NotBlank(message = "管控操作不能为空")
    private String action;

    @Size(max = 255, message = "原因最长 255 字")
    private String reason;
}
