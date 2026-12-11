package com.campus.takeout.ai.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * AI 对话点餐请求。message 为唯一必填项，shopId 可选（限定某店铺）。
 */
@Data
public class AiChatRequest {

    @NotBlank(message = "消息不能为空")
    @Size(max = 200, message = "消息最多 200 字")
    private String message;

    /** 可选：会话标识，用于多轮对话；为空则按单轮处理 */
    @Size(max = 64, message = "会话标识最多 64 字")
    private String sessionId;

    /** 可选：只在指定店铺内筛选 */
    private Long shopId;

    /** 返回条数，默认 3，最多 5 */
    @Min(value = 1, message = "推荐条数至少 1 条")
    @Max(value = 5, message = "推荐条数最多 5 条")
    private Integer limit;
}
