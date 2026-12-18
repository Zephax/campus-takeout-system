package com.campus.takeout.ai.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 规则解析出的点餐条件。大模型只使用这些条件组织话术，不参与查库。
 */
@Data
public class AiIntent {

    /** 用户原话，仅用于提示词与兜底文案 */
    private String rawText = "";

    /** 预算上限，null 表示不限 */
    private BigDecimal budget;

    /** 是否明确要求不辣 */
    private boolean avoidSpicy;

    /** 口味偏好：清淡、酸甜、香辣…… */
    private final List<String> flavors = new ArrayList<>();

    /** 品类偏好：饭、面、饮品、沙拉…… */
    private final List<String> categories = new ArrayList<>();

    /** 数量：1-10 份，null 表示未提及；驱动前端按数量加购 */
    private Integer quantity;

    /** 时段：早餐/午餐/晚餐/夜宵，null 表示未提及；以关联品类加分方式参与推荐 */
    private String mealTime;

    /** 排除条件（归一化）：香菜、葱、蒜、猪肉、牛肉、鸡肉、鸡蛋、海鲜；「不要辣」仍走 avoidSpicy */
    private final List<String> excludes = new ArrayList<>();

    public boolean isEmpty() {
        return budget == null && !avoidSpicy && quantity == null && mealTime == null
                && flavors.isEmpty() && categories.isEmpty() && excludes.isEmpty();
    }
}
