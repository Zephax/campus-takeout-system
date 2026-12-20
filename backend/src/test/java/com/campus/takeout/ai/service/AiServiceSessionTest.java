package com.campus.takeout.ai.service;

import com.campus.takeout.ai.config.AiProperties;
import com.campus.takeout.ai.dto.AiRecommendation;
import com.campus.takeout.ai.dto.AiSessionMessage;
import com.campus.takeout.ai.dto.AiSessionSummary;
import com.campus.takeout.ai.entity.AiChatLog;
import com.campus.takeout.ai.mapper.AiChatLogMapper;
import com.campus.takeout.ai.mapper.AiReviewMapper;
import com.campus.takeout.category.mapper.CategoryMapper;
import com.campus.takeout.product.mapper.ProductMapper;
import com.campus.takeout.shop.mapper.ShopMapper;
import com.campus.takeout.shop.service.ShopAccessService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 会话持久化单测：列表映射、meta 解析与容错、limit 钳制。
 */
class AiServiceSessionTest {

    private final AiChatLogMapper chatLogMapper = mock(AiChatLogMapper.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private AiService aiService;

    @BeforeEach
    void setUp() {
        aiService = new AiService(
                mock(ProductMapper.class), mock(CategoryMapper.class), mock(ShopMapper.class),
                new AiIntentParser(), mock(AiLlmClient.class), mock(LlmIntentExtractor.class),
                chatLogMapper, new AiProperties(), objectMapper, mock(AiReviewMapper.class),
                mock(ShopAccessService.class));
    }

    @Test
    void listSessionsMapsRows() {
        when(chatLogMapper.selectSessionSummaries(anyLong(), anyInt()))
                .thenReturn(List.of(new AiChatLogMapper.SessionRow("s1", "最后一句话", LocalDateTime.of(2026, 12, 18, 10, 0), 4L)));

        List<AiSessionSummary> sessions = aiService.listSessions(2L, 20);
        assertThat(sessions).hasSize(1);
        assertThat(sessions.get(0).getSessionId()).isEqualTo("s1");
        assertThat(sessions.get(0).getLastMessage()).isEqualTo("最后一句话");
        assertThat(sessions.get(0).getMessageCount()).isEqualTo(4L);
    }

    @Test
    void listSessionsClampsLimit() {
        aiService.listSessions(2L, 999);
        verify(chatLogMapper).selectSessionSummaries(2L, 50);
    }

    @Test
    void listSessionsEmptyForNullUser() {
        assertThat(aiService.listSessions(null, 20)).isEmpty();
    }

    @Test
    void sessionMessagesParseMeta() throws Exception {
        AiChatLog assistant = new AiChatLog();
        assistant.setRole("assistant");
        assistant.setContent("推荐了这些");
        assistant.setCreateTime(LocalDateTime.of(2026, 12, 18, 10, 1));
        AiRecommendation rec = new AiRecommendation();
        rec.setId(1L);
        rec.setName("皮蛋瘦肉粥");
        assistant.setMeta(objectMapper.writeValueAsString(
                java.util.Map.of("products", List.of(rec), "clarify", true)));

        when(chatLogMapper.selectRecentMessages(anyLong(), anyString(), anyInt())).thenReturn(List.of(assistant));

        List<AiSessionMessage> messages = aiService.getSessionMessages(2L, "s1");
        assertThat(messages).hasSize(1);
        assertThat(messages.get(0).isClarify()).isTrue();
        assertThat(messages.get(0).getProducts()).hasSize(1);
        assertThat(messages.get(0).getProducts().get(0).getName()).isEqualTo("皮蛋瘦肉粥");
    }

    @Test
    void sessionMessagesTolerateBrokenMeta() {
        AiChatLog assistant = new AiChatLog();
        assistant.setRole("assistant");
        assistant.setContent("纯文本兜底");
        assistant.setMeta("{not-json");

        when(chatLogMapper.selectRecentMessages(anyLong(), anyString(), anyInt())).thenReturn(List.of(assistant));

        List<AiSessionMessage> messages = aiService.getSessionMessages(2L, "s1");
        assertThat(messages).hasSize(1);
        assertThat(messages.get(0).getContent()).isEqualTo("纯文本兜底");
        assertThat(messages.get(0).getProducts()).isEmpty();
        assertThat(messages.get(0).isClarify()).isFalse();
    }

    @Test
    void sessionMessagesTolerateNullMetaAndNullUser() {
        AiChatLog user = new AiChatLog();
        user.setRole("user");
        user.setContent("来点吃的");
        when(chatLogMapper.selectRecentMessages(anyLong(), anyString(), anyInt())).thenReturn(List.of(user));

        List<AiSessionMessage> messages = aiService.getSessionMessages(2L, "s1");
        assertThat(messages).hasSize(1);
        assertThat(messages.get(0).getProducts()).isEmpty();

        assertThat(aiService.getSessionMessages(null, "s1")).isEmpty();
        assertThat(aiService.getSessionMessages(2L, " ")).isEmpty();
    }
}
