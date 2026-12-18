package com.campus.takeout.ai.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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
            {"面", "面", "拉面", "拌面", "面条"},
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

    /** 超过 10 份的“数量”大概率是误识别，直接丢弃 */
    public static final int MAX_QUANTITY = 10;

    /** 中文数字 → 数值（数量解析用，只支持单个数字字符） */
    public static final Map<String, Integer> NUMBERS = Map.ofEntries(
            Map.entry("一", 1), Map.entry("二", 2), Map.entry("两", 2), Map.entry("三", 3),
            Map.entry("四", 4), Map.entry("五", 5), Map.entry("六", 6), Map.entry("七", 7),
            Map.entry("八", 8), Map.entry("九", 9), Map.entry("十", 10));

    /** 第一项是归一化时段，其余是用户可能说出的同义词 */
    public static final String[][] MEAL_GROUPS = {
            {"早餐", "早餐", "早饭"},
            {"午餐", "午餐", "午饭", "中饭"},
            {"晚餐", "晚餐", "晚饭"},
            {"夜宵", "夜宵", "宵夜"}
    };

    /** 归一化后的时段白名单，供 LLM 抽取校验与提示词使用 */
    public static final List<String> MEALS = normalized(MEAL_GROUPS);

    /** 时段 → 关联品类：时段不直接查库，而是以关联品类加分方式参与推荐打分 */
    public static final Map<String, List<String>> MEAL_CATEGORIES = Map.of(
            "早餐", List.of("汤粥", "饮品"),
            "午餐", List.of("饭", "面", "套餐"),
            "晚餐", List.of("炒菜", "饭"),
            "夜宵", List.of("炸物"));

    /** 第一项是归一化排除条件，其余是用户可能说出的同义词；「不要辣」仍走 avoidSpicy，不在此列 */
    public static final String[][] EXCLUDE_GROUPS = {
            {"香菜", "香菜"},
            {"葱", "葱", "葱花"},
            {"蒜", "蒜"},
            {"猪肉", "猪肉", "猪", "肉丝", "里脊", "五花肉"},
            {"牛肉", "牛肉"},
            {"鸡肉", "鸡肉", "鸡"},
            {"鸡蛋", "鸡蛋", "蛋"},
            {"海鲜", "海鲜", "虾", "鱼"}
    };

    /** 归一化后的排除白名单 */
    public static final List<String> EXCLUDES = normalized(EXCLUDE_GROUPS);

    private IntentVocabulary() {
    }

    /** 把归一化排除词展开为全部同义词，供描述文本硬过滤使用（归一化词未必出现在文本中） */
    public static List<String> expandExcludes(List<String> excludes) {
        List<String> result = new ArrayList<>();
        for (String[] group : EXCLUDE_GROUPS) {
            if (excludes.contains(group[0])) {
                for (int i = 1; i < group.length; i++) {
                    result.add(group[i]);
                }
            }
        }
        return result;
    }

    /** 把归一化口味/品类 token 展开为全部同义词，供文本匹配打分（归一化词未必字面出现在文本中） */
    public static List<String> expandTokens(List<String> tokens) {
        List<String> result = new ArrayList<>();
        for (String[][] groups : new String[][][]{FLAVOR_GROUPS, CATEGORY_GROUPS}) {
            for (String[] group : groups) {
                if (tokens.contains(group[0])) {
                    for (String synonym : group) {
                        if (!result.contains(synonym)) {
                            result.add(synonym);
                        }
                    }
                }
            }
        }
        return result;
    }

    private static List<String> normalized(String[][] groups) {
        List<String> result = new ArrayList<>(groups.length);
        for (String[] group : groups) {
            result.add(group[0]);
        }
        return List.copyOf(result);
    }
}
