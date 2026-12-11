package com.campus.takeout.ai.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 点餐意图的归一化词汇表（唯一事实来源）。
 * <p>
 * 供规则解析 {@link AiIntentParser} 与 LLM 抽取校验 {@link LlmIntentExtractor} 共用，
 * 保证“模型能输出的类别”和“系统能落地的类别”完全一致，避免模型编造无法入库的品类。
 */
public final class IntentVocabulary {

    /** 超过 1000 元的“预算”大概率是误识别（如学号、日期），直接丢弃 */
    public static final BigDecimal MAX_BUDGET = new BigDecimal("1000");

    /** 第一项是归一化后的口味，其余是用户可能说出的同义词 */
    public static final String[][] FLAVOR_GROUPS = {
            {"清淡", "清淡", "少油", "少盐", "健康", "低脂", "轻食"},
            {"酸甜", "酸甜", "酸酸甜甜"},
            {"甜", "甜品", "甜口"},
            {"咸鲜", "咸鲜", "咸香"},
            {"香辣", "香辣", "麻辣", "重辣"},
            {"软糯", "软糯", "软烂"},
            {"酥脆", "酥脆", "香脆"}
    };

    /** 第一项是归一化后的品类，其余是用户可能说出的同义词 */
    public static final String[][] CATEGORY_GROUPS = {
            {"饭", "米饭", "盖饭", "炒饭", "拌饭"},
            {"面", "拉面", "拌面", "面条"},
            {"粉", "米粉", "米线", "螺蛳粉"},
            {"饮品", "饮品", "饮料", "喝的", "奶茶", "咖啡", "果汁", "可乐", "柠檬水"},
            {"炒菜", "小炒", "炒菜", "家常菜"},
            {"汤粥", "汤", "粥"},
            {"套餐", "套餐", "组合"},
            {"沙拉", "沙拉", "轻食", "减脂"},
            {"炸物", "炸鸡", "炸", "烤串", "烧烤", "小吃"},
            {"肉类", "牛肉", "猪肉", "鸡肉", "鸡胸", "肉"},
            {"素食", "素", "蔬菜", "青菜"}
    };

    /** 归一化后的口味白名单（各 group[0]），供 LLM 抽取校验与提示词使用 */
    public static final List<String> FLAVORS = normalized(FLAVOR_GROUPS);

    /** 归一化后的品类白名单（各 group[0]） */
    public static final List<String> CATEGORIES = normalized(CATEGORY_GROUPS);

    private IntentVocabulary() {
    }

    private static List<String> normalized(String[][] groups) {
        List<String> result = new ArrayList<>(groups.length);
        for (String[] group : groups) {
            result.add(group[0]);
        }
        return List.copyOf(result);
    }
}
