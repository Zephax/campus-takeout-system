package com.campus.takeout.ai.dto;

import lombok.Data;

/**
 * 菜品介绍生成响应。source 为 LLM 或 RULE。
 */
@Data
public class AiDescriptionResponse {

    private String description;

    private String source;
}
