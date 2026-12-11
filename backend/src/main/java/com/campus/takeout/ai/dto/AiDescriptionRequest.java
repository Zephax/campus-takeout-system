package com.campus.takeout.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 菜品文案生成请求。字段与商家端现有调用保持一致：name + categoryId + categoryName。
 */
@Data
public class AiDescriptionRequest {

    @NotBlank(message = "菜品名称不能为空")
    @Size(max = 50, message = "菜品名称最多 50 字")
    private String name;

    private Long categoryId;

    @Size(max = 20, message = "分类名称最多 20 字")
    private String categoryName;

    /** 可选：商家补充的关键词，如“现炒、微辣、学生套餐” */
    @Size(max = 100, message = "关键词最多 100 字")
    private String keywords;
}
