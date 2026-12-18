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
}
