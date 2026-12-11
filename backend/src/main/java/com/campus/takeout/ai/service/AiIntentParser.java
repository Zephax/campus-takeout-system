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
 * 口味/品类同义词词典统一放在 {@link IntentVocabulary}，与 LLM 抽取的白名单同源，
 * 避免两处口径不一致。大模型只负责把候选组织成推荐理由，解析与筛选永远走本地规则，
 * 因此远程模型不可用时点餐流程完全不受影响。
 */
@Component
public class AiIntentParser {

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
        collectGroups(text, IntentVocabulary.FLAVOR_GROUPS, intent.getFlavors());
        collectGroups(text, IntentVocabulary.CATEGORY_GROUPS, intent.getCategories());
        return intent;
    }

    /**
     * 简单继承：把 previous 中 current 未明确表达的字段补进来。
     * 供规则模式的多轮兜底使用（无 LLM 时无法做真正的指代消解，只能叠加条件）。
     */
    public AiIntent merge(AiIntent current, AiIntent previous) {
        if (previous == null) {
            return current;
        }
        if (current.getBudget() == null && previous.getBudget() != null) {
            current.setBudget(previous.getBudget());
        }
        current.setAvoidSpicy(current.isAvoidSpicy() || previous.isAvoidSpicy());
        for (String flavor : previous.getFlavors()) {
            if (!current.getFlavors().contains(flavor)) {
                current.getFlavors().add(flavor);
            }
        }
        for (String category : previous.getCategories()) {
            if (!current.getCategories().contains(category)) {
                current.getCategories().add(category);
            }
        }
        return current;
    }

    private BigDecimal extractBudget(String text) {
        for (Pattern pattern : BUDGET_PATTERNS) {
            Matcher matcher = pattern.matcher(text);
            if (!matcher.find()) {
                continue;
            }
            try {
                BigDecimal value = new BigDecimal(matcher.group(1));
                if (value.signum() > 0 && value.compareTo(IntentVocabulary.MAX_BUDGET) <= 0) {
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
