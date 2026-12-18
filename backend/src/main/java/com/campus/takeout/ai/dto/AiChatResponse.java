package com.campus.takeout.ai.dto;

import lombok.Data;

import java.util.List;

/**
 * AI 对话/推荐统一响应。
 * products 是唯一可信的候选来源，reply 只是话术，二者都可为空但接口始终成功。
 */
@Data
public class AiChatResponse {

    private String reply;

    /** 规则解析出的条件，便于前端调试与展示 */
    private AiIntent intent;

    private List<AiRecommendation> products;

    /** LLM：大模型仅润色了理由；RULE：完全本地规则 */
    private String source;

    /** 意图解析来源：RULE / LLM */
    private String intentSource;

    /** 会话标识回显，便于前端调试 */
    private String sessionId;

    /** 是否放宽了预算等硬条件 */
    private boolean relaxed;

    /** 是否澄清轮：意图为空时反问用户，products 为空，前端可渲染快捷追问 chips */
    private boolean clarify;

    /** 后端是否配置了大模型（false 时前端可提示多轮理解有限） */
    private boolean llmAvailable;
}
