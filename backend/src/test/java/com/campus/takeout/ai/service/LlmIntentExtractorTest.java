package com.campus.takeout.ai.service;

import com.campus.takeout.ai.dto.AiIntent;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LlmIntentExtractorTest {

    private final AiLlmClient llmClient = mock(AiLlmClient.class);
    private final LlmIntentExtractor extractor = new LlmIntentExtractor(llmClient);

    @Test
    void emptyWhenModelUnavailable() {
        when(llmClient.available()).thenReturn(false);
        assertThat(extractor.extract("想吃点下饭的", List.of())).isEmpty();
    }

    @Test
    void emptyWhenMessageBlank() {
        when(llmClient.available()).thenReturn(true);
        assertThat(extractor.extract("   ", List.of())).isEmpty();
    }

    @Test
    void emptyWhenLlmReturnsNull() {
        when(llmClient.available()).thenReturn(true);
        when(llmClient.extractIntent("想吃点下饭的", List.of())).thenReturn(null);
        assertThat(extractor.extract("想吃点下饭的", List.of())).isEmpty();
    }

    @Test
    void filtersHallucinatedAndClampsBudget() {
        when(llmClient.available()).thenReturn(true);
        AiIntent raw = new AiIntent();
        raw.setBudget(new BigDecimal("99999"));
        raw.setAvoidSpicy(true);
        raw.getFlavors().addAll(List.of("清淡", "粤式"));
        raw.getCategories().addAll(List.of("沙拉", "不存在的品类"));
        when(llmClient.extractIntent("msg", List.of())).thenReturn(raw);

        Optional<AiIntent> result = extractor.extract("msg", List.of());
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
        when(llmClient.extractIntent("msg", List.of())).thenReturn(raw);

        assertThat(extractor.extract("msg", List.of())).isPresent();
        assertThat(extractor.extract("msg", List.of()).get().getBudget()).isNull();
    }

    @Test
    void capsEachFieldToThree() {
        when(llmClient.available()).thenReturn(true);
        AiIntent raw = new AiIntent();
        raw.getFlavors().addAll(List.of("清淡", "酸甜", "甜", "咸鲜"));
        when(llmClient.extractIntent("msg", List.of())).thenReturn(raw);

        assertThat(extractor.extract("msg", List.of()).get().getFlavors()).hasSize(3);
    }

    @Test
    void forwardsHistoryToLlm() {
        when(llmClient.available()).thenReturn(true);
        AiIntent raw = new AiIntent();
        when(llmClient.extractIntent(anyString(), anyList())).thenReturn(raw);

        List<AiLlmClient.ChatTurn> history = List.of(new AiLlmClient.ChatTurn("user", "想吃点下饭的"));
        extractor.extract("那不要辣", history);

        verify(llmClient).extractIntent("那不要辣", history);
    }

    @Test
    void validatesQuantityMealTimeAndExcludes() {
        when(llmClient.available()).thenReturn(true);
        AiIntent raw = new AiIntent();
        raw.setQuantity(99);                        // 超上限，丢弃
        raw.setMealTime("下午茶");                   // 不在白名单，丢弃
        raw.getExcludes().addAll(List.of("香菜", "芥末"));
        when(llmClient.extractIntent("msg", List.of())).thenReturn(raw);

        AiIntent intent = extractor.extract("msg", List.of()).get();
        assertThat(intent.getQuantity()).isNull();
        assertThat(intent.getMealTime()).isNull();
        assertThat(intent.getExcludes()).containsExactly("香菜");
    }

    @Test
    void keepsValidQuantityAndMealTime() {
        when(llmClient.available()).thenReturn(true);
        AiIntent raw = new AiIntent();
        raw.setQuantity(2);
        raw.setMealTime("夜宵");
        when(llmClient.extractIntent("msg", List.of())).thenReturn(raw);

        AiIntent intent = extractor.extract("msg", List.of()).get();
        assertThat(intent.getQuantity()).isEqualTo(2);
        assertThat(intent.getMealTime()).isEqualTo("夜宵");
    }
}
