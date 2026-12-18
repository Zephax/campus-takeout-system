package com.campus.takeout.ai.service;

import com.campus.takeout.ai.dto.AiIntent;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * LLM 意图抽取：把自然语言交给大模型提取结构化条件，再用本地白名单校验。
 * <p>
 * 校验通过 {@link IntentVocabulary} 把模型输出收窄到系统能落地的口味/品类，
 * 防止模型编造不存在的类别或越权字段。模型不可用、失败或抽取为空时返回 empty，
 * 由 {@link AiService} 回退规则解析。
 */
@Component
public class LlmIntentExtractor {

    /** 单个意图字段最多保留的条目数，避免模型塞入过多值 */
    private static final int MAX_EACH = 3;

    private final AiLlmClient llmClient;

    public LlmIntentExtractor(AiLlmClient llmClient) {
        this.llmClient = llmClient;
    }

    /** 抽取并校验（结合对话历史做指代消解）；模型不可用/失败时返回 empty */
    public Optional<AiIntent> extract(String message, List<AiLlmClient.ChatTurn> history) {
        if (!StringUtils.hasText(message) || !llmClient.available()) {
            return Optional.empty();
        }
        AiIntent raw = llmClient.extractIntent(message, history);
        if (raw == null) {
            return Optional.empty();
        }
        return Optional.of(validate(message, raw));
    }

    private AiIntent validate(String message, AiIntent raw) {
        AiIntent intent = new AiIntent();
        intent.setRawText(message);

        BigDecimal budget = raw.getBudget();
        if (budget != null && budget.signum() > 0
                && budget.compareTo(IntentVocabulary.MAX_BUDGET) <= 0) {
            intent.setBudget(budget);
        }
        intent.setAvoidSpicy(raw.isAvoidSpicy());

        Integer quantity = raw.getQuantity();
        if (quantity != null && quantity >= 1 && quantity <= IntentVocabulary.MAX_QUANTITY) {
            intent.setQuantity(quantity);
        }
        String mealTime = raw.getMealTime();
        if (mealTime != null && IntentVocabulary.MEALS.contains(mealTime.trim())) {
            intent.setMealTime(mealTime.trim());
        }

        intent.getFlavors().addAll(filter(raw.getFlavors(), IntentVocabulary.FLAVORS));
        intent.getCategories().addAll(filter(raw.getCategories(), IntentVocabulary.CATEGORIES));
        intent.getExcludes().addAll(filter(raw.getExcludes(), IntentVocabulary.EXCLUDES));
        return intent;
    }

    private List<String> filter(List<String> values, List<String> whitelist) {
        List<String> result = new ArrayList<>();
        if (values == null) {
            return result;
        }
        for (String value : values) {
            if (value == null) {
                continue;
            }
            String v = value.trim();
            if (v.isEmpty() || !whitelist.contains(v) || result.contains(v)) {
                continue;
            }
            result.add(v);
            if (result.size() >= MAX_EACH) {
                break;
            }
        }
        return result;
    }
}
