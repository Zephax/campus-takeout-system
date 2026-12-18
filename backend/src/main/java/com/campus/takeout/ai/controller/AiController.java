package com.campus.takeout.ai.controller;

import com.campus.takeout.ai.dto.AiChatRequest;
import com.campus.takeout.ai.dto.AiChatResponse;
import com.campus.takeout.ai.dto.AiDescriptionRequest;
import com.campus.takeout.ai.dto.AiDescriptionResponse;
import com.campus.takeout.ai.dto.AiRecommendRequest;
import com.campus.takeout.ai.dto.AiSessionMessage;
import com.campus.takeout.ai.dto.AiSessionSummary;
import com.campus.takeout.ai.service.AiService;
import com.campus.takeout.common.Result;
import com.campus.takeout.security.AuthInterceptor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * AI 点餐接口。完整路径带 context-path，例如 POST /api/ai/chat。
 * <p>
 * 三个接口都保证「业务可用」：模型不可用时返回规则筛选结果，不抛错、不阻断点餐。
 */
@Tag(name = "AI 点餐")
@RestController
@RequestMapping("/ai")
public class AiController {

    private final AiService aiService;
    private final TaskExecutor taskExecutor;

    public AiController(AiService aiService, TaskExecutor taskExecutor) {
        this.aiService = aiService;
        this.taskExecutor = taskExecutor;
    }

    @Operation(summary = "对话点餐（支持多轮会话，规则解析条件 + 查库返回候选）")
    @PostMapping("/chat")
    public Result<AiChatResponse> chat(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                       @Valid @RequestBody AiChatRequest request) {
        return Result.ok(aiService.chat(request, userId));
    }

    @Operation(summary = "对话点餐流式版（SSE：intent/delta/done 事件，LLM 不可用时 done 直接返回规则话术）")
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                 @Valid @RequestBody AiChatRequest request) {
        // SseEmitter 在 handler 返回前只缓存事件，必须把处理交给线程池并立即返回，
        // 否则 delta 会被缓到处理结束后一次性回放，流式退化为一次性下发且长期占用 servlet 线程
        SseEmitter emitter = new SseEmitter(60_000L);
        taskExecutor.execute(() -> aiService.chatStream(request, userId, emitter));
        return emitter;
    }

    @Operation(summary = "智能推荐（支持预算/口味/品类结构化条件）")
    @PostMapping("/recommend")
    public Result<AiChatResponse> recommend(@Valid @RequestBody AiRecommendRequest request) {
        return Result.ok(aiService.recommend(request));
    }

    @Operation(summary = "AI 会话列表（按最近消息倒序，供恢复历史对话）")
    @GetMapping("/sessions")
    public Result<List<AiSessionSummary>> sessions(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                                   @RequestParam(defaultValue = "20") Integer limit) {
        return Result.ok(aiService.listSessions(userId, limit));
    }

    @Operation(summary = "AI 会话消息（正序，最近 50 条）")
    @GetMapping("/sessions/{sessionId}/messages")
    public Result<List<AiSessionMessage>> sessionMessages(
            @RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
            @PathVariable String sessionId) {
        return Result.ok(aiService.getSessionMessages(userId, sessionId));
    }

    @Operation(summary = "生成菜品介绍（模型不可用时用模板）")
    @PostMapping("/generate-description")
    public Result<AiDescriptionResponse> generateDescription(
            @Valid @RequestBody AiDescriptionRequest request) {
        return Result.ok(aiService.generateDescription(request));
    }
}
