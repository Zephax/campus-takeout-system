package com.campus.takeout.ai.service;

import com.campus.takeout.ai.config.AiProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * SSE 帧解析单测：只覆盖 {@link AiLlmClient#extractSseDelta}，
 * 流式 HTTP 调用依赖外网，不在单测范围。
 */
class AiLlmClientTest {

    private AiLlmClient client;

    @BeforeEach
    void setUp() {
        client = new AiLlmClient(new AiProperties(), new ObjectMapper());
    }

    @Test
    void doneSignalReturnsEmpty() {
        assertEquals("", client.extractSseDelta("data: [DONE]"));
    }

    @Test
    void deltaContentExtracted() {
        String line = "data: {\"choices\":[{\"delta\":{\"content\":\"按你的要求\"}}]}";
        assertEquals("按你的要求", client.extractSseDelta(line));
    }

    @Test
    void frameWithoutContentReturnsNull() {
        // 首帧通常只带 role，没有 content
        String line = "data: {\"choices\":[{\"delta\":{\"role\":\"assistant\"}}]}";
        assertNull(client.extractSseDelta(line));
    }

    @Test
    void nonDataLinesIgnored() {
        assertNull(client.extractSseDelta("event: message"));
        assertNull(client.extractSseDelta(": keep-alive"));
        assertNull(client.extractSseDelta(""));
        assertNull(client.extractSseDelta(null));
    }

    @Test
    void invalidJsonIgnored() {
        assertNull(client.extractSseDelta("data: {not-json"));
    }

    @Test
    void contentNullReturnsNull() {
        String line = "data: {\"choices\":[{\"delta\":{\"content\":null}}]}";
        assertNull(client.extractSseDelta(line));
    }

    @Test
    void emptyContentReturnsNull() {
        // 首帧通常只带 role、content 为空串：必须跳过而不是当成 [DONE] 结束流
        String line = "data: {\"choices\":[{\"delta\":{\"role\":\"assistant\",\"content\":\"\"}}]}";
        assertNull(client.extractSseDelta(line));
    }
}
