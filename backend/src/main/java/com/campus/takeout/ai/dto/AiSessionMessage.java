package com.campus.takeout.ai.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * AI 会话中的一条消息（正序），供前端恢复历史对话。
 */
@Data
public class AiSessionMessage {

    /** user / assistant */
    private String role;

    private String content;

    private LocalDateTime createTime;

    /** 仅 assistant 行：从 meta 解析出的推荐卡片；老数据（无 meta）为空 */
    private List<AiRecommendation> products = new ArrayList<>();

    /** 仅 assistant 行：是否为澄清追问轮 */
    private boolean clarify;
}
