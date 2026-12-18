package com.campus.takeout.ai.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 会话摘要：按最近消息倒序返回，供前端自动恢复最近会话与列表展示。
 */
@Data
public class AiSessionSummary {

    private String sessionId;

    /** 该会话最后一条消息内容，前端用于列表摘要展示 */
    private String lastMessage;

    private LocalDateTime lastTime;

    private Long messageCount;
}
