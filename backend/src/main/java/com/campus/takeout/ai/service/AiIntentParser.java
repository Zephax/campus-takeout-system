package com.campus.takeout.ai.service;

import com.campus.takeout.ai.dto.AiIntent;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 规则意图解析：不依赖大模型，先用正则和关键词把自然语言拆成
 * 预算 / 忌辣 / 口味 / 品类四类可查库条件。
 * <p>
 * 大模型只负责把候选组织成推荐理由，解析与筛选永远走本地规则，
 * 因此远程模型不可用时点餐流程完全不受影响。
 */
@Component
public class AiIntentParser {

    /** 超过 1000 元的“预算”大概率是误识别（如学号、日期），直接丢弃 */
    private static final BigDecimal MAX_BUDGET = new BigDecimal("1000");

    private static final List<Pattern> BUDGET_PATTERNS = List.of(
            // 预算 20 / 不超过 20 / 最多 20 元
            Pattern.compile("(?:预算|不超过|最多|低于|少于|控制在|价格在)\\s*[¥￥]?\\s*(\\d+(?:\\.\\d+)?)"),
            // ￥20 / ¥20
            Pattern.compile("[¥￥]\\s*(\\d+(?:\\.\\d+)?)"),
            // 20 元以内 / 15 块左右
            Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(?:元|块|块钱|rmb|RMB)\\s*(?:以内|以下|内|左右|封顶)?"),
            // 20 以内 / 20 以下（不带货币单位）
            Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(?:以内|以下|封顶)")
    );

    private static final String[] NO_SPICY_MARKERS = {
            "不辣", "不要辣", "别放辣", "别辣", "忌辣", "不吃辣", "少辣"
    };

    /** 第一项是归一化后的口味，其余是用户可能说出的同义词 */
    private static final String[][] FLAVOR_GROUPS = {
            {"清淡", "清淡", "少油", "少盐", "健康", "低脂", "轻食"},
            {"酸甜", "酸甜", "酸酸甜甜"},
            {"甜", "甜品", "甜口"},
            {"咸鲜", "咸鲜", "咸香"},
            {"香辣", "香辣", "麻辣", "重辣"},
            {"软糯", "软糯", "软烂"},
            {"酥脆", "酥脆", "香脆"}
    };

    /** 第一项是归一化后的品类，其余是用户可能说出的同义词 */
    private static final String[][] CATEGORY_GROUPS = {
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

    public AiIntent parse(String message) {
        AiIntent intent = new AiIntent();
        String text = message == null ? "" : message.trim();
        intent.setRawText(text);
        intent.setBudget(extractBudget(text));
        intent.setAvoidSpicy(containsAny(text, NO_SPICY_MARKERS));

        // 用户明确说“不辣”时不把“辣”当成口味偏好
        if (!intent.isAvoidSpicy() && text.contains("辣")) {
            intent.getFlavors().add("香辣");
        }
        collectGroups(text, FLAVOR_GROUPS, intent.getFlavors());
        collectGroups(text, CATEGORY_GROUPS, intent.getCategories());
        return intent;
    }

    private BigDecimal extractBudget(String text) {
        for (Pattern pattern : BUDGET_PATTERNS) {
            Matcher matcher = pattern.matcher(text);
            if (!matcher.find()) {
                continue;
            }
            try {
                BigDecimal value = new BigDecimal(matcher.group(1));
                if (value.signum() > 0 && value.compareTo(MAX_BUDGET) <= 0) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // 正则已限制数字格式，这里只做防御
            }
        }
        return null;
    }

    private void collectGroups(String text, String[][] groups, List<String> target) {
        for (String[] group : groups) {
            for (int i = 1; i < group.length; i++) {
                if (text.contains(group[i])) {
                    if (!target.contains(group[0])) {
                        target.add(group[0]);
                    }
                    break;
                }
            }
        }
    }

    private boolean containsAny(String text, String[] markers) {
        for (String marker : markers) {
            if (text.contains(marker)) {
                return true;
            }
        }
        return false;
    }
}
