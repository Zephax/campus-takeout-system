package com.campus.takeout.ai.config;

import com.campus.takeout.ai.mapper.AiChatLogMapper;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiChatLogCleanerTest {

    private final AiChatLogMapper chatLogMapper = mock(AiChatLogMapper.class);
    private final AiProperties properties = mock(AiProperties.class);
    private final AiChatLogCleaner cleaner = new AiChatLogCleaner(chatLogMapper, properties);

    @Test
    void cleanupDisabledWhenRetentionNotPositive() {
        when(properties.getHistoryRetentionDays()).thenReturn(0);
        cleaner.cleanupExpired();
        verify(chatLogMapper, never()).delete(any());
    }

    @Test
    void cleanupDeletesOldLogs() {
        when(properties.getHistoryRetentionDays()).thenReturn(30);
        when(chatLogMapper.delete(any())).thenReturn(3);
        cleaner.cleanupExpired();
        verify(chatLogMapper).delete(any());
    }
}
