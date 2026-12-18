package com.campus.takeout.ai.service;

import com.campus.takeout.ai.dto.AiIntent;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AiIntentParserTest {

    private final AiIntentParser parser = new AiIntentParser();

    @Test
    void parseBudget() {
        assertThat(parser.parse("预算 20 元").getBudget()).isEqualByComparingTo("20");
        assertThat(parser.parse("不超过 15").getBudget()).isEqualByComparingTo("15");
        assertThat(parser.parse("￥30 以内").getBudget()).isEqualByComparingTo("30");
    }

    @Test
    void parseAvoidSpicy() {
        assertThat(parser.parse("不要辣").isAvoidSpicy()).isTrue();
        assertThat(parser.parse("忌辣").isAvoidSpicy()).isTrue();
        assertThat(parser.parse("想吃甜的").isAvoidSpicy()).isFalse();
    }

    @Test
    void parseFlavorSynonyms() {
        AiIntent intent = parser.parse("来点少油少盐的");
        assertThat(intent.getFlavors()).contains("清淡");
    }

    @Test
    void parseCategorySynonyms() {
        AiIntent intent = parser.parse("想喝奶茶");
        assertThat(intent.getCategories()).contains("饮品");
    }

    @Test
    void spicyOnlyWhenNotAvoiding() {
        // “不要辣”不应把“辣”当成口味偏好
        AiIntent avoid = parser.parse("不要辣");
        assertThat(avoid.isAvoidSpicy()).isTrue();
        assertThat(avoid.getFlavors()).doesNotContain("香辣");

        // 单独的“辣”视为香辣偏好
        assertThat(parser.parse("想吃辣的").getFlavors()).contains("香辣");
    }

    @Test
    void ignoreStudentIdAsBudget() {
        // 学号这类大数字不应被当成预算
        assertThat(parser.parse("学号 20230001").getBudget()).isNull();
    }

    @Test
    void mergeInheritsMissingFields() {
        AiIntent prev = parser.parse("预算 20 元，想吃米饭");
        AiIntent current = parser.parse("再来个清淡的");
        parser.merge(current, prev);
        assertThat(current.getBudget()).isEqualByComparingTo("20");
        assertThat(current.getCategories()).contains("饭");
        assertThat(current.getFlavors()).contains("清淡");
    }

    @Test
    void mergeCurrentBudgetWins() {
        AiIntent prev = parser.parse("预算 20 元");
        AiIntent current = parser.parse("预算 30 元");
        parser.merge(current, prev);
        assertThat(current.getBudget()).isEqualByComparingTo("30");
    }

    @Test
    void parseQuantityChineseAndDigit() {
        assertThat(parser.parse("来两份米饭").getQuantity()).isEqualTo(2);
        assertThat(parser.parse("要 3 杯奶茶").getQuantity()).isEqualTo(3);
        assertThat(parser.parse("随便吃点").getQuantity()).isNull();
    }

    @Test
    void quantityOverTenDropped() {
        assertThat(parser.parse("来十二份米饭").getQuantity()).isNull();
        assertThat(parser.parse("来 20 份").getQuantity()).isNull();
    }

    @Test
    void parseMealTimeSynonyms() {
        assertThat(parser.parse("早餐吃什么").getMealTime()).isEqualTo("早餐");
        assertThat(parser.parse("午饭来点下饭的").getMealTime()).isEqualTo("午餐");
        assertThat(parser.parse("宵夜来点小吃").getMealTime()).isEqualTo("夜宵");
    }

    @Test
    void parseExcludesOnlyWithNegation() {
        assertThat(parser.parse("不要香菜").getExcludes()).contains("香菜");
        assertThat(parser.parse("别放葱花").getExcludes()).contains("葱");
        // 没有否定标记时不算排除
        assertThat(parser.parse("有香菜吗").getExcludes()).isEmpty();
        // “不要辣”仍走 avoidSpicy，不进 excludes
        AiIntent noSpicy = parser.parse("不要辣");
        assertThat(noSpicy.isAvoidSpicy()).isTrue();
        assertThat(noSpicy.getExcludes()).isEmpty();
    }

    @Test
    void excludeWordNotCountedAsCategoryPreference() {
        // “不要牛肉”中的“牛肉”只进入排除，不误入品类偏好
        AiIntent intent = parser.parse("想吃面，不要牛肉");
        assertThat(intent.getExcludes()).contains("牛肉");
        assertThat(intent.getCategories()).contains("面");
        assertThat(intent.getCategories()).doesNotContain("肉类");
    }

    @Test
    void negationBindsToAdjacentWordOnly() {
        // “不要辣”里的“不要”不得污染同句后面的“牛肉”
        AiIntent spicy = parser.parse("不要辣，想吃牛肉面");
        assertThat(spicy.isAvoidSpicy()).isTrue();
        assertThat(spicy.getExcludes()).isEmpty();

        // “不吃猪肉，想吃牛肉”：只排除猪肉，不排除想吃的那份牛肉
        AiIntent pork = parser.parse("不吃猪肉，想吃牛肉");
        assertThat(pork.getExcludes()).contains("猪肉");
        assertThat(pork.getExcludes()).doesNotContain("牛肉");

        // 否定词跨过逗号不算
        AiIntent far = parser.parse("不要香菜，来份牛肉面");
        assertThat(far.getExcludes()).contains("香菜");
        assertThat(far.getExcludes()).doesNotContain("牛肉");
    }

    @Test
    void excludeEggCoversCommonSynonyms() {
        // “不要鸡蛋”展开同义词含“蛋”，能过滤蛋炒饭/番茄炒蛋/蛋花汤
        AiIntent intent = parser.parse("不要鸡蛋");
        assertThat(intent.getExcludes()).contains("鸡蛋");
        assertThat(IntentVocabulary.expandExcludes(intent.getExcludes())).contains("蛋");
    }

    @Test
    void hugeDigitQuantityDoesNotThrow() {
        assertThat(parser.parse("12345678901 份").getQuantity()).isNull();
    }

    @Test
    void mergeInheritsNewFieldsAndUnionsExcludes() {
        AiIntent prev = parser.parse("早餐，两份，不要香菜");
        AiIntent current = parser.parse("换点便宜的");
        parser.merge(current, prev);
        assertThat(current.getMealTime()).isEqualTo("早餐");
        assertThat(current.getQuantity()).isEqualTo(2);
        assertThat(current.getExcludes()).contains("香菜");
    }

    @Test
    void isEmptyCoversNewDimensions() {
        assertThat(parser.parse("两份").isEmpty()).isFalse();
        assertThat(parser.parse("夜宵").isEmpty()).isFalse();
        assertThat(parser.parse("不要香菜").isEmpty()).isFalse();
        assertThat(parser.parse("随便").isEmpty()).isTrue();
    }
}
