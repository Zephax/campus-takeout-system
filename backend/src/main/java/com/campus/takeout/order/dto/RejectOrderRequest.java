package com.campus.takeout.order.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 商家拒单请求体。拒单原因必填由业务层校验（与取消等写接口一致，不信任前端）。
 */
@Data
public class RejectOrderRequest {

    @Size(max = 255, message = "拒单原因最长 255 个字符")
    private String reason;
}