package com.campus.takeout.ai.service;

import com.campus.takeout.ai.dto.AiIntent;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LlmIntentExtractorTest {

    private final AiLlmClient llmClient = mock(AiLlmClient.class);
    private final LlmIntentExtractor extractor = new LlmIntentExtractor(llmClient);

    @Test
    void emptyWhenModelUnavailable() {
        when(llmClient.available()).thenReturn(false);
        assertThat(extractor.extract("想吃点下饭的")).isEmpty();
    }

    @Test
    void emptyWhenMessageBlank() {
        when(llmClient.available()).thenReturn(true);
        assertThat(extractor.extract("   ")).isEmpty();
    }

    @Test
    void emptyWhenLlmReturnsNull() {
        when(llmClient.available()).thenReturn(true);
        when(llmClient.extractIntent("想吃点下饭的")).thenReturn(null);
        assertThat(extractor.extract("想吃点下饭的")).isEmpty();
    }

    @Test
    void filtersHallucinatedAndClampsBudget() {
        when(llmClient.available()).thenReturn(true);
        AiIntent raw = new AiIntent();
        raw.setBudget(new BigDecimal("99999"));
        raw.setAvoidSpicy(true);
        raw.getFlavors().addAll(List.of("清淡", "粤式"));
        raw.getCategories().addAll(List.of("沙拉", "不存在的品类"));
        when(llmClient.extractIntent("msg")).thenReturn(raw);

        Optional<AiIntent> result = extractor.extract("msg");
        assertThat(result).isPresent();
        AiIntent intent = result.get();
        assertThat(intent.getBudget()).isNull();                      // 99999 超上限被丢弃
        assertThat(intent.isAvoidSpicy()).isTrue();
        assertThat(intent.getFlavors()).containsExactly("清淡");       // 粤式被白名单过滤
        assertThat(intent.getCategories()).containsExactly("沙拉");    // 不存在的品类被过滤
        assertThat(intent.getRawText()).isEqualTo("msg");
    }

    @Test
    void negativeBudgetDropped() {
        when(llmClient.available()).thenReturn(true);
        AiIntent raw = new AiIntent();
        raw.setBudget(new BigDecimal("-5"));
        when(llmClient.extractIntent("msg")).thenReturn(raw);

        assertThat(extractor.extract("msg")).isPresent();
        assertThat(extractor.extract("msg").get().getBudget()).isNull();
    }

    @Test
    void capsEachFieldToThree() {
        when(llmClient.available()).thenReturn(true);
        AiIntent raw = new AiIntent();
        raw.getFlavors().addAll(List.of("清淡", "酸甜", "甜", "咸鲜"));
        when(llmClient.extractIntent("msg")).thenReturn(raw);

        assertThat(extractor.extract("msg").get().getFlavors()).hasSize(3);
    }
}
