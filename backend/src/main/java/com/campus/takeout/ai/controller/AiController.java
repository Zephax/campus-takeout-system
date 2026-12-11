package com.campus.takeout.ai.controller;

import com.campus.takeout.ai.dto.AiChatRequest;
import com.campus.takeout.ai.dto.AiChatResponse;
import com.campus.takeout.ai.dto.AiDescriptionRequest;
import com.campus.takeout.ai.dto.AiDescriptionResponse;
import com.campus.takeout.ai.dto.AiRecommendRequest;
import com.campus.takeout.ai.service.AiService;
import com.campus.takeout.common.Result;
import com.campus.takeout.security.AuthInterceptor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    @Operation(summary = "对话点餐（支持多轮会话，规则解析条件 + 查库返回候选）")
    @PostMapping("/chat")
    public Result<AiChatResponse> chat(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                       @Valid @RequestBody AiChatRequest request) {
        return Result.ok(aiService.chat(request, userId));
    }

    @Operation(summary = "智能推荐（支持预算/口味/品类结构化条件）")
    @PostMapping("/recommend")
    public Result<AiChatResponse> recommend(@Valid @RequestBody AiRecommendRequest request) {
        return Result.ok(aiService.recommend(request));
    }

    @Operation(summary = "生成菜品介绍（模型不可用时用模板）")
    @PostMapping("/generate-description")
    public Result<AiDescriptionResponse> generateDescription(
            @Valid @RequestBody AiDescriptionRequest request) {
        return Result.ok(aiService.generateDescription(request));
    }
}
