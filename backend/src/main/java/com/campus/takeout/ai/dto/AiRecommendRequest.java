package com.campus.takeout.ai.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 结构化推荐请求：预算 / 口味 / 品类既可单独传，也可只传一句 message。
 */
@Data
public class AiRecommendRequest {

    @Size(max = 200, message = "消息最多 200 字")
    private String message;

    @DecimalMin(value = "0.01", message = "预算必须大于 0")
    private BigDecimal budget;

    @Size(max = 20, message = "口味最多 20 字")
    private String taste;

    @Size(max = 20, message = "品类最多 20 字")
    private String category;

    private Long shopId;

    @Min(value = 1, message = "推荐条数至少 1 条")
    @Max(value = 5, message = "推荐条数最多 5 条")
    private Integer limit;
}
