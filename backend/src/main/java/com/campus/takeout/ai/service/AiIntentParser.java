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

    /** 排除条件的否定标记：出现这些词时才把匹配到的食材计入排除 */
    private static final String[] NEGATION_MARKERS = {
            "不要", "不吃", "别放", "不放", "忌", "去掉", "少放"
    };

    /** 数量表达式：两/2 份、三碗、四杯、五串 */
    private static final Pattern QUANTITY_PATTERN =
            Pattern.compile("([一两二三四五六七八九十0-9]+)\\s*(?:份|个|碗|杯|串)");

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
        intent.setQuantity(extractQuantity(text));
        collectMealTime(text, intent);
        collectExcludes(text, intent);
        // 排除词组先从文本剔除，避免「不要牛肉」中的“牛肉”误入品类偏好
        String filtered = removeExcludeWords(text, intent);
        collectGroups(filtered, IntentVocabulary.FLAVOR_GROUPS, intent.getFlavors());
        collectGroups(filtered, IntentVocabulary.CATEGORY_GROUPS, intent.getCategories());
        return intent;
    }

    /** 把已解析出的排除词（含同义词）从文本中剔除，供口味/品类收集使用 */
    private String removeExcludeWords(String text, AiIntent intent) {
        if (intent.getExcludes().isEmpty()) {
            return text;
        }
        String filtered = text;
        for (String word : IntentVocabulary.expandExcludes(intent.getExcludes())) {
            filtered = filtered.replace(word, "");
        }
        return filtered;
    }

    /**
     * 简单继承：把 previous 中 current 未明确表达的字段补进来。
     * 数量/时段缺失时继承历史；排除条件取并集（用户只说一次就持续生效）。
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
        if (current.getQuantity() == null && previous.getQuantity() != null) {
            current.setQuantity(previous.getQuantity());
        }
        if (current.getMealTime() == null && previous.getMealTime() != null) {
            current.setMealTime(previous.getMealTime());
        }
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
        for (String exclude : previous.getExcludes()) {
            if (!current.getExcludes().contains(exclude)) {
                current.getExcludes().add(exclude);
            }
        }
        return current;
    }

    private Integer extractQuantity(String text) {
        Matcher matcher = QUANTITY_PATTERN.matcher(text);
        if (!matcher.find()) {
            return null;
        }
        return parseQuantityToken(matcher.group(1));
    }

    private Integer parseQuantityToken(String token) {
        if (token.matches("\\d+")) {
            // 1-10 最多两位，超长直接丢弃，同时避免 Integer.parseInt 溢出
            if (token.length() > 2) {
                return null;
            }
            int value = Integer.parseInt(token);
            return value >= 1 && value <= IntentVocabulary.MAX_QUANTITY ? value : null;
        }
        // 中文数字只支持单字符（一/两/三…）；多字符（如“十二”）语义不确定，直接丢弃
        if (token.length() != 1) {
            return null;
        }
        Integer value = IntentVocabulary.NUMBERS.get(token);
        return value != null && value <= IntentVocabulary.MAX_QUANTITY ? value : null;
    }

    private void collectMealTime(String text, AiIntent intent) {
        for (String[] group : IntentVocabulary.MEAL_GROUPS) {
            for (int i = 1; i < group.length; i++) {
                if (text.contains(group[i])) {
                    intent.setMealTime(group[0]);
                    return;
                }
            }
        }
    }

    /**
     * 排除条件解析：否定标记必须与食材词邻近（同一小句内紧邻其前），避免
     * 「不要辣，想吃牛肉面」中的“不要”把“牛肉”误判为排除。
     */
    private void collectExcludes(String text, AiIntent intent) {
        // 先剥离忌辣短语，避免“不要辣”里的“不要”污染排除解析
        String cleaned = text;
        for (String marker : NO_SPICY_MARKERS) {
            cleaned = cleaned.replace(marker, " ");
        }
        for (String[] group : IntentVocabulary.EXCLUDE_GROUPS) {
            for (int i = 1; i < group.length; i++) {
                if (isNegated(cleaned, group[i])) {
                    if (!intent.getExcludes().contains(group[0])) {
                        intent.getExcludes().add(group[0]);
                    }
                    break;
                }
            }
        }
    }

    /** 食材词每次出现时，其前同一小句内紧邻（≤4 字）出现否定标记才算排除 */
    private boolean isNegated(String text, String word) {
        int from = 0;
        while (true) {
            int idx = text.indexOf(word, from);
            if (idx < 0) {
                return false;
            }
            String before = text.substring(Math.max(0, idx - 4), idx);
            // 遇到标点/空格截断，避免跨句绑定
            int cut = -1;
            for (char p : new char[]{'，', '。', ',', ' ', ';', '；'}) {
                cut = Math.max(cut, before.lastIndexOf(p));
            }
            if (cut >= 0) {
                before = before.substring(cut + 1);
            }
            for (String marker : NEGATION_MARKERS) {
                if (before.contains(marker)) {
                    return true;
                }
            }
            from = idx + word.length();
        }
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
