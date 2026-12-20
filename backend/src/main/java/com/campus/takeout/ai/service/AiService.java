package com.campus.takeout.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.takeout.ai.config.AiProperties;
import com.campus.takeout.ai.dto.AiChatRequest;
import com.campus.takeout.ai.dto.AiChatResponse;
import com.campus.takeout.ai.dto.AiDescriptionRequest;
import com.campus.takeout.ai.dto.AiDescriptionResponse;
import com.campus.takeout.ai.dto.AiIntent;
import com.campus.takeout.ai.dto.AiRecommendation;
import com.campus.takeout.ai.dto.AiRecommendRequest;
import com.campus.takeout.ai.dto.AiSessionMessage;
import com.campus.takeout.ai.dto.AiSessionSummary;
import com.campus.takeout.ai.entity.AiChatLog;
import com.campus.takeout.ai.mapper.AiChatLogMapper;
import com.campus.takeout.ai.mapper.AiReviewMapper;
import com.campus.takeout.category.entity.Category;
import com.campus.takeout.category.mapper.CategoryMapper;
import com.campus.takeout.product.entity.Product;
import com.campus.takeout.product.mapper.ProductMapper;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import com.campus.takeout.shop.service.ShopAccessService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * AI 点餐编排：意图解析（规则/LLM，支持多轮上下文）→ 查 product 表 → 打分排序 → 组织话术。
 * <p>
 * 查库与筛选 100% 由本地规则完成；大模型只负责意图抽取与候选确定后的润色。
 * 未配置 AI_API_KEY、超时、模型返回异常都自动回退规则文案，接口始终返回 200，
 * 保证 AI 故障不会阻断点餐。
 */
@Service
public class AiService {

    private static final Logger log = LoggerFactory.getLogger(AiService.class);

    private static final int DEFAULT_LIMIT = 3;
    private static final int MAX_LIMIT = 5;
    /** 一次最多取 200 条在售菜品参与打分，避免全表扫描与内存放大 */
    private static final int MAX_CANDIDATE_POOL = 200;

    /** 会话消息恢复上限（正序返回最近 50 条） */
    private static final int SESSION_MESSAGE_LIMIT = 50;

    /** 会话列表默认/上限条数 */
    private static final int DEFAULT_SESSION_LIMIT = 20;
    private static final int MAX_SESSION_LIMIT = 50;

    /** 澄清追问文案变体，按会话历史条数轮换，避免连续追问重复 */
    private static final List<String> CLARIFY_TEXTS = List.of(
            "好的～告诉我预算、口味（比如不要辣）或想吃的类型（饭、面、饮品…），我马上帮你挑。",
            "没问题！说一下你的预算和口味偏好，或者想吃哪一类？我来推荐。"
    );

    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;
    private final ShopMapper shopMapper;
    private final AiIntentParser intentParser;
    private final AiLlmClient llmClient;
    private final LlmIntentExtractor llmIntentExtractor;
    private final AiChatLogMapper chatLogMapper;
    private final AiProperties properties;
    private final ObjectMapper objectMapper;
    private final AiReviewMapper reviewMapper;
    private final ShopAccessService shopAccessService;

    public AiService(ProductMapper productMapper, CategoryMapper categoryMapper, ShopMapper shopMapper,
                     AiIntentParser intentParser, AiLlmClient llmClient,
                     LlmIntentExtractor llmIntentExtractor, AiChatLogMapper chatLogMapper,
                     AiProperties properties, ObjectMapper objectMapper, AiReviewMapper reviewMapper,
                     ShopAccessService shopAccessService) {
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.shopMapper = shopMapper;
        this.intentParser = intentParser;
        this.llmClient = llmClient;
        this.llmIntentExtractor = llmIntentExtractor;
        this.chatLogMapper = chatLogMapper;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.reviewMapper = reviewMapper;
        this.shopAccessService = shopAccessService;
    }

    /** 对话点餐：加载历史 → 意图解析（规则/LLM，带上下文）→ 候选菜品 → 写历史；意图为空时反问澄清 */
    public AiChatResponse chat(AiChatRequest request, Long userId) {
        List<AiLlmClient.ChatTurn> history = loadHistory(userId, request.getSessionId());
        Resolved resolved = resolveIntent(request.getMessage(), history);
        AiChatResponse response;
        if (resolved.intent().isEmpty()) {
            response = clarifyResponse(resolved.intent(), request.getSessionId(), history.size());
        } else {
            response = recommend(resolved.intent(), request.getShopId(), request.getLimit());
            response.setIntentSource(resolved.source());
        }
        response.setSessionId(request.getSessionId());
        saveHistory(userId, request.getSessionId(), request.getMessage(), response);
        return response;
    }

    /**
     * SSE 流式对话：意图解析与查库同步完成，LLM 话术逐块推送 delta，最终以 done 事件收尾。
     * 事件顺序保证 intent → delta → done；澄清轮不推 delta 直接 done；任何异常推 error 事件并完成，不抛给容器。
     */
    public void chatStream(AiChatRequest request, Long userId, SseEmitter emitter) {
        try {
            List<AiLlmClient.ChatTurn> history = loadHistory(userId, request.getSessionId());
            Resolved resolved = resolveIntent(request.getMessage(), history);
            AiChatResponse response;
            if (resolved.intent().isEmpty()) {
                sendEvent(emitter, "intent", Map.of("intentSource", "RULE"));
                response = clarifyResponse(resolved.intent(), request.getSessionId(), history.size());
            } else {
                sendEvent(emitter, "intent", Map.of("intentSource", resolved.source()));
                RecommendBase base = recommendBase(resolved.intent(), request.getShopId(), request.getLimit());
                AiLlmClient.LlmReply llmReply = llmClient.streamOrganize(resolved.intent(), base.products(),
                        delta -> sendEvent(emitter, "delta", Map.of("text", delta)));
                response = buildResponse(base, resolved.intent(), llmReply);
                response.setIntentSource(resolved.source());
            }
            response.setSessionId(request.getSessionId());
            // 先写历史再发 done：done 送达即表示本轮已入库，避免客户端回退重发造成重复历史
            saveHistory(userId, request.getSessionId(), request.getMessage(), response);
            sendEvent(emitter, "done", response);
        } catch (Exception e) {
            log.warn("AI 流式对话异常：{}", e.getMessage());
            sendEvent(emitter, "error", Map.of("message", "AI 服务暂时不可用，请稍后再试"));
        } finally {
            try {
                emitter.complete();
            } catch (Exception ignored) {
                // 客户端已断开，无需处理
            }
        }
    }

    /** 意图完全为空时反问用户：文案按会话历史条数轮换；写历史后由下一轮上下文承接 */
    private AiChatResponse clarifyResponse(AiIntent intent, String sessionId, int historySize) {
        AiChatResponse response = new AiChatResponse();
        response.setReply(CLARIFY_TEXTS.get(Math.floorMod(historySize, CLARIFY_TEXTS.size())));
        response.setIntent(intent);
        response.setProducts(List.of());
        response.setSource("RULE");
        response.setIntentSource("RULE");
        response.setSessionId(sessionId);
        response.setClarify(true);
        response.setLlmAvailable(llmClient.available());
        return response;
    }

    /** SSE 事件推送（data 序列化为 JSON 字符串）；客户端断开时静默忽略，剩余流程照常收尾 */
    private void sendEvent(SseEmitter emitter, String name, Object data) {
        try {
            emitter.send(SseEmitter.event().name(name).data(objectMapper.writeValueAsString(data)));
        } catch (Exception e) {
            log.debug("SSE 推送失败（客户端可能已断开）：{}", e.getMessage());
        }
    }

    /** 结构化推荐：预算 / 口味 / 品类可直接传，也可只依赖 message（无历史上下文） */
    public AiChatResponse recommend(AiRecommendRequest request) {
        Resolved resolved = resolveIntent(request.getMessage(), List.of());
        AiIntent intent = resolved.intent();
        if (request.getBudget() != null) {
            intent.setBudget(request.getBudget());
        }
        if (StringUtils.hasText(request.getTaste()) && !intent.getFlavors().contains(request.getTaste().trim())) {
            intent.getFlavors().add(request.getTaste().trim());
        }
        if (StringUtils.hasText(request.getCategory())
                && !intent.getCategories().contains(request.getCategory().trim())) {
            intent.getCategories().add(request.getCategory().trim());
        }
        AiChatResponse response = recommend(intent, request.getShopId(), request.getLimit());
        response.setIntentSource(resolved.source());
        return response;
    }

    /** 意图解析三段式：规则优先（快路径）→ LLM 抽取 → 规则兜底；有多轮上下文时优先走 LLM */
    private Resolved resolveIntent(String message, List<AiLlmClient.ChatTurn> history) {
        String mode = properties.getIntentMode() == null ? "RULE_FIRST" : properties.getIntentMode().trim();
        boolean hasContext = history != null && !history.isEmpty();
        // 有上下文时给规则解析做简单继承，作为 LLM 失败/无 key 时的兜底
        AiIntent rule = hasContext ? parseRuleWithInheritance(message, history) : intentParser.parse(message);
        if ("RULE_ONLY".equalsIgnoreCase(mode)) {
            return new Resolved(rule, "RULE");
        }
        if (!hasContext && "RULE_FIRST".equalsIgnoreCase(mode) && !rule.isEmpty()) {
            return new Resolved(rule, "RULE");
        }
        Optional<AiIntent> llm = llmIntentExtractor.extract(message, history);
        if (llm.isPresent()) {
            return new Resolved(llm.get(), "LLM");
        }
        return new Resolved(rule, "RULE");
    }

    /** 规则模式的简单继承：把最近一条用户历史的条件并入本轮，弥补无 LLM 时的指代缺失 */
    private AiIntent parseRuleWithInheritance(String message, List<AiLlmClient.ChatTurn> history) {
        AiIntent current = intentParser.parse(message);
        if (history == null || history.isEmpty()) {
            return current;
        }
        for (int i = history.size() - 1; i >= 0; i--) {
            AiLlmClient.ChatTurn turn = history.get(i);
            if ("user".equals(turn.role())) {
                return intentParser.merge(current, intentParser.parse(turn.content()));
            }
        }
        return current;
    }

    private record Resolved(AiIntent intent, String source) {
    }

    private AiChatResponse recommend(AiIntent intent, Long shopId, Integer limit) {
        RecommendBase base = recommendBase(intent, shopId, limit);
        return buildResponse(base, intent, llmClient.organize(intent, base.products()));
    }

    /** 规则推荐阶段：查库 → 打分 → 规则理由与话术，全程不涉及远程调用 */
    private RecommendBase recommendBase(AiIntent intent, Long shopId, Integer limit) {
        int size = limit == null ? DEFAULT_LIMIT : Math.max(1, Math.min(limit, MAX_LIMIT));

        List<Product> raw = queryCandidates(intent, shopId, false);
        boolean budgetRelaxed = false;
        // 预算内没有任何在售菜品时放宽预算，但仍保留口味/品类/忌辣条件
        if (raw.isEmpty() && intent.getBudget() != null) {
            raw = queryCandidates(intent, shopId, true);
            budgetRelaxed = !raw.isEmpty();
        }

        Map<Long, String> categoryNames = loadCategoryNames(raw);
        Map<Long, String> shopNames = loadShopNames(raw);
        Map<Long, AiReviewMapper.RatingRow> ratings = loadProductRatings(raw);
        RankResult rankResult = rank(raw, categoryNames, intent, size, ratings);
        boolean relaxed = budgetRelaxed;
        if (!rankResult.matched() && !intent.isEmpty()) {
            relaxed = true;
        }

        boolean budgetRelaxedForView = budgetRelaxed;
        List<AiRecommendation> products = rankResult.products().stream()
                .map(product -> toView(product, categoryNames, shopNames, intent, budgetRelaxedForView, ratings))
                .toList();
        return new RecommendBase(products, ruleReply(products, intent, relaxed), relaxed);
    }

    /** LLM 组织话术阶段：llmReply 为空（未配置/失败）时保留规则文案 */
    private AiChatResponse buildResponse(RecommendBase base, AiIntent intent, AiLlmClient.LlmReply llmReply) {
        String source = "RULE";
        String reply = base.ruleReply();
        if (llmReply != null) {
            boolean llmUsed = false;
            if (StringUtils.hasText(llmReply.reply())) {
                reply = llmReply.reply().trim();
                llmUsed = true;
            }
            for (AiRecommendation product : base.products()) {
                String reason = llmReply.reasons().get(product.getId());
                if (StringUtils.hasText(reason)) {
                    product.setReason(reason);
                    llmUsed = true;
                }
            }
            if (llmUsed) {
                source = "LLM";
            }
        }

        AiChatResponse response = new AiChatResponse();
        response.setReply(reply);
        response.setIntent(intent);
        response.setProducts(base.products());
        response.setSource(source);
        response.setRelaxed(base.relaxed());
        response.setLlmAvailable(llmClient.available());
        return response;
    }

    /** 规则推荐阶段的中间结果 */
    private record RecommendBase(List<AiRecommendation> products, String ruleReply, boolean relaxed) {
    }

    /** 菜品文案生成：远程模型可用时用模型，否则模板兜底 */
    public AiDescriptionResponse generateDescription(AiDescriptionRequest request) {
        String categoryName = request.getCategoryName();
        if (!StringUtils.hasText(categoryName) && request.getCategoryId() != null) {
            Category category = categoryMapper.selectById(request.getCategoryId());
            if (category != null) {
                categoryName = category.getName();
            }
        }

        String llmDescription = llmClient.generateDescription(
                new AiLlmClient.AiDescriptionRequestLike(request.getName(), categoryName, request.getKeywords()));
        if (StringUtils.hasText(llmDescription)) {
            AiDescriptionResponse response = new AiDescriptionResponse();
            response.setDescription(llmDescription.trim());
            response.setSource("LLM");
            return response;
        }

        String feature;
        if (StringUtils.hasText(request.getKeywords())) {
            feature = request.getKeywords().trim();
        } else if (StringUtils.hasText(categoryName)) {
            feature = categoryName + "搭配，现点现做";
        } else {
            feature = "现点现做";
        }
        String description = request.getName().trim() + "选用当日新鲜食材，" + feature
                + "，口感稳定，是同学们复购率很高的选择。";

        AiDescriptionResponse response = new AiDescriptionResponse();
        response.setDescription(description);
        response.setSource("RULE");
        return response;
    }

    private List<AiLlmClient.ChatTurn> loadHistory(Long userId, String sessionId) {
        if (userId == null || !StringUtils.hasText(sessionId)) {
            return List.of();
        }
        LambdaQueryWrapper<AiChatLog> wrapper = new LambdaQueryWrapper<AiChatLog>()
                .eq(AiChatLog::getUserId, userId)
                .eq(AiChatLog::getSessionId, sessionId)
                .orderByDesc(AiChatLog::getId)
                .last("LIMIT " + properties.getHistorySize());
        List<AiChatLog> logs = chatLogMapper.selectList(wrapper);
        List<AiLlmClient.ChatTurn> history = new ArrayList<>(logs.size());
        for (int i = logs.size() - 1; i >= 0; i--) {
            AiChatLog log = logs.get(i);
            history.add(new AiLlmClient.ChatTurn(log.getRole(), log.getContent()));
        }
        return history;
    }

    private void saveHistory(Long userId, String sessionId, String userMessage, AiChatResponse response) {
        if (userId == null || !StringUtils.hasText(sessionId)) {
            return;
        }
        try {
            chatLogMapper.insert(toLog(userId, sessionId, "user", userMessage, null));
            chatLogMapper.insert(toLog(userId, sessionId, "assistant", response.getReply(), buildMeta(response)));
        } catch (Exception e) {
            log.warn("AI 对话历史写入失败：{}", e.getMessage());
        }
    }

    private AiChatLog toLog(Long userId, String sessionId, String role, String content, String meta) {
        AiChatLog log = new AiChatLog();
        log.setUserId(userId);
        log.setSessionId(sessionId);
        log.setRole(role);
        log.setContent(content);
        log.setMeta(meta);
        return log;
    }

    /** 助手消息附加数据：推荐卡片与澄清标记，供会话恢复使用；序列化失败降级 null */
    private String buildMeta(AiChatResponse response) {
        try {
            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("products", response.getProducts() == null ? List.of() : response.getProducts());
            meta.put("clarify", response.isClarify());
            return objectMapper.writeValueAsString(meta);
        } catch (Exception e) {
            log.debug("AI 会话 meta 序列化失败：{}", e.getMessage());
            return null;
        }
    }

    /** 会话摘要列表（最近消息倒序），供前端恢复最近会话 */
    public List<AiSessionSummary> listSessions(Long userId, Integer limit) {
        if (userId == null) {
            return List.of();
        }
        int size = limit == null ? DEFAULT_SESSION_LIMIT : Math.max(1, Math.min(limit, MAX_SESSION_LIMIT));
        List<AiSessionSummary> sessions = new ArrayList<>();
        for (AiChatLogMapper.SessionRow row : chatLogMapper.selectSessionSummaries(userId, size)) {
            AiSessionSummary summary = new AiSessionSummary();
            summary.setSessionId(row.sessionId());
            summary.setLastMessage(row.content());
            summary.setLastTime(row.createTime());
            summary.setMessageCount(row.messageCount());
            sessions.add(summary);
        }
        return sessions;
    }

    /** 会话消息（正序，最近 SESSION_MESSAGE_LIMIT 条）；meta 解析容错，坏数据按纯文本恢复 */
    public List<AiSessionMessage> getSessionMessages(Long userId, String sessionId) {
        if (userId == null || !StringUtils.hasText(sessionId)) {
            return List.of();
        }
        List<AiChatLog> logs = chatLogMapper.selectRecentMessages(userId, sessionId, SESSION_MESSAGE_LIMIT);
        List<AiSessionMessage> messages = new ArrayList<>(logs.size());
        for (AiChatLog log : logs) {
            AiSessionMessage message = new AiSessionMessage();
            message.setRole(log.getRole());
            message.setContent(log.getContent());
            message.setCreateTime(log.getCreateTime());
            parseMeta(log.getMeta(), message);
            messages.add(message);
        }
        return messages;
    }

    /** 解析助手消息 meta（products/clarify）；为空或坏 JSON 时保持纯文本 */
    private void parseMeta(String meta, AiSessionMessage message) {
        if (!StringUtils.hasText(meta)) {
            return;
        }
        try {
            JsonNode node = objectMapper.readTree(meta);
            message.setClarify(node.path("clarify").asBoolean(false));
            JsonNode productsNode = node.path("products");
            if (productsNode.isArray()) {
                for (JsonNode item : productsNode) {
                    message.getProducts().add(objectMapper.treeToValue(item, AiRecommendation.class));
                }
            }
        } catch (Exception e) {
            log.debug("AI 会话 meta 解析失败，按纯文本恢复：{}", e.getMessage());
        }
    }

    private List<Product> queryCandidates(AiIntent intent, Long shopId, boolean ignoreBudget) {
        // 只推荐当前可接单店铺（营业中、未被管理员强制关闭、商家审核通过且账号启用）
        List<Long> openShopIds = shopAccessService.orderableShopIds();
        if (openShopIds.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, Product.STATUS_ON_SHELF)
                .gt(Product::getStock, 0)
                .in(Product::getShopId, openShopIds)
                .eq(shopId != null, Product::getShopId, shopId)
                .le(!ignoreBudget && intent.getBudget() != null, Product::getPrice, intent.getBudget())
                .orderByDesc(Product::getSales)
                .orderByAsc(Product::getId);
        List<Product> all = productMapper.selectList(wrapper);
        // 候选池均衡：超过上限时按店铺各取 TopN，避免老店销量垄断候选池
        if (all.size() <= MAX_CANDIDATE_POOL) {
            return all;
        }
        return balanceCandidates(all);
    }

    /** 候选池按店铺均衡截断：每家店按销量取前 N 条，合并后总量不超过上限 */
    private List<Product> balanceCandidates(List<Product> products) {
        Map<Long, List<Product>> byShop = new LinkedHashMap<>();
        for (Product product : products) {
            byShop.computeIfAbsent(product.getShopId(), k -> new ArrayList<>()).add(product);
        }
        int perShop = Math.max(1, MAX_CANDIDATE_POOL / Math.max(1, byShop.size()));
        List<Product> balanced = new ArrayList<>();
        for (List<Product> items : byShop.values()) {
            balanced.addAll(items.stream().limit(perShop).toList());
        }
        return balanced;
    }

    private RankResult rank(List<Product> products, Map<Long, String> categoryNames,
                            AiIntent intent, int limit, Map<Long, AiReviewMapper.RatingRow> ratings) {
        // 每个归一化 token 独立计分（同义词展开后任一命中即计一次），避免“炸鸡”同时命中“炸鸡/炸”双计
        List<String> flavorTokens = new ArrayList<>(intent.getFlavors());
        List<String> categoryTokens = new ArrayList<>(intent.getCategories());
        // 排除条件展开为同义词做硬过滤（归一化词未必直接出现在文本中）
        List<String> excludeWords = IntentVocabulary.expandExcludes(intent.getExcludes());
        // 时段关联品类仅做加分，不进入 tokens（不参与 matched 判定，避免把主食类早餐菜品整体过滤掉）
        List<String> mealCategories = intent.getMealTime() == null ? List.of()
                : IntentVocabulary.MEAL_CATEGORIES.getOrDefault(intent.getMealTime(), List.of());
        boolean hasTokens = !flavorTokens.isEmpty() || !categoryTokens.isEmpty();

        List<Scored> scored = new ArrayList<>(products.size());
        for (Product product : products) {
            String name = safe(product.getName());
            String description = safe(product.getDescription());
            String categoryName = safe(categoryNames.get(product.getCategoryId()));
            String haystack = name + " " + description + " " + categoryName;
            // “不要辣”是硬条件：描述里出现辣直接排除，不做任何降级
            if (intent.isAvoidSpicy() && haystack.contains("辣")) {
                continue;
            }
            // 排除食材同样硬过滤
            if (!excludeWords.isEmpty() && containsAny(haystack, excludeWords)) {
                continue;
            }

            int tokenScore = 0;
            for (String token : flavorTokens) {
                tokenScore += matchScore(name, categoryName, description, IntentVocabulary.expandTokens(List.of(token)));
            }
            for (String token : categoryTokens) {
                tokenScore += matchScore(name, categoryName, description, IntentVocabulary.expandTokens(List.of(token)));
            }
            int mealBonus = 0;
            for (String mealCategory : mealCategories) {
                if (name.contains(mealCategory) || categoryName.contains(mealCategory)) {
                    mealBonus += 2;
                }
            }
            // 评分权重：(avg-3)*2 后收敛到 ±2，不超过品类命中（3 分）量级，不喧宾夺主
            AiReviewMapper.RatingRow rating = ratings.get(product.getId());
            int ratingBonus = rating == null ? 0
                    : Math.max(-2, Math.min(2, (int) Math.round((rating.avgRating() - 3) * 2)));
            scored.add(new Scored(product, tokenScore + mealBonus + ratingBonus, tokenScore));
        }

        boolean matched = !hasTokens || scored.stream().anyMatch(item -> item.tokenScore() > 0);
        if (hasTokens && matched) {
            scored.removeIf(item -> item.tokenScore() <= 0);
        }
        scored.sort(Comparator
                .comparingInt(Scored::score).reversed()
                .thenComparing((Scored item) -> salesOf(item.product()), Comparator.reverseOrder())
                .thenComparing(item -> item.product().getPrice()));
        // 店铺多样性重排：轮转取各店得分最高菜品，避免推荐结果清一色来自同一家店
        List<Scored> diversified = diversifyByShop(scored);

        List<Product> result = diversified.stream().limit(limit).map(Scored::product).toList();
        return new RankResult(result, matched);
    }

    /** 单个归一化 token 的匹配得分：同义词任一命中即加分，同一 token 只计一次（名称 4 / 品类 3 / 描述 1） */
    private int matchScore(String name, String categoryName, String description, List<String> synonyms) {
        for (String synonym : synonyms) {
            if (name.contains(synonym)) {
                return 4;
            }
        }
        for (String synonym : synonyms) {
            if (categoryName.contains(synonym)) {
                return 3;
            }
        }
        for (String synonym : synonyms) {
            if (description.contains(synonym)) {
                return 1;
            }
        }
        return 0;
    }

    /** 按店铺轮转重排：依次取各店当前得分最高的菜品，保证推荐结果店间分散 */
    List<Scored> diversifyByShop(List<Scored> scored) {
        Map<Long, List<Scored>> byShop = new LinkedHashMap<>();
        for (Scored item : scored) {
            byShop.computeIfAbsent(item.product().getShopId(), k -> new ArrayList<>()).add(item);
        }
        List<Scored> result = new ArrayList<>(scored.size());
        int round = 0;
        boolean added;
        do {
            added = false;
            for (List<Scored> items : byShop.values()) {
                if (round < items.size()) {
                    result.add(items.get(round));
                    added = true;
                }
            }
            round++;
        } while (added);
        return result;
    }

    private Map<Long, AiReviewMapper.RatingRow> loadProductRatings(List<Product> products) {
        List<Long> ids = products.stream()
                .map(Product::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        try {
            Map<Long, AiReviewMapper.RatingRow> ratings = new HashMap<>();
            for (AiReviewMapper.RatingRow row : reviewMapper.selectProductRatingsByIds(ids)) {
                ratings.put(row.productId(), row);
            }
            return ratings;
        } catch (Exception e) {
            // 评分聚合失败（如旧库缺 product_id 列）不阻断推荐，本次忽略评分
            log.warn("评分聚合查询失败，本次推荐忽略评分：{}", e.getMessage());
            return Map.of();
        }
    }

    private boolean containsAny(String haystack, List<String> words) {
        for (String word : words) {
            if (haystack.contains(word)) {
                return true;
            }
        }
        return false;
    }

    private AiRecommendation toView(Product product, Map<Long, String> categoryNames,
                                    Map<Long, String> shopNames, AiIntent intent, boolean budgetRelaxed,
                                    Map<Long, AiReviewMapper.RatingRow> ratings) {
        AiRecommendation view = new AiRecommendation();
        view.setId(product.getId());
        view.setName(product.getName());
        view.setPrice(product.getPrice());
        view.setDescription(product.getDescription());
        view.setImage(product.getImage());
        view.setShopId(product.getShopId());
        view.setShopName(shopNames.get(product.getShopId()));
        view.setCategoryName(categoryNames.get(product.getCategoryId()));
        AiReviewMapper.RatingRow rating = ratings.get(product.getId());
        if (rating != null) {
            view.setRating(rating.avgRating());
            view.setReviewCount(rating.reviewCount());
        }
        view.setQuantity(intent.getQuantity() == null ? 1 : intent.getQuantity());
        view.setSpicyLevel(product.getSpicyLevel());
        view.setReason(ruleReason(product, intent, budgetRelaxed, rating));
        return view;
    }

    private String ruleReason(Product product, AiIntent intent, boolean budgetRelaxed,
                              AiReviewMapper.RatingRow rating) {
        List<String> parts = new ArrayList<>();
        if (intent.getBudget() != null) {
            String price = product.getPrice() == null ? ""
                    : product.getPrice().stripTrailingZeros().toPlainString();
            parts.add(budgetRelaxed ? "¥" + price + "（略超预算）" : "¥" + price + "，预算内");
        }
        if (intent.isAvoidSpicy()) {
            parts.add("不辣");
        } else if (!intent.getFlavors().isEmpty()) {
            parts.add(String.join("、", intent.getFlavors()));
        }
        if (!intent.getCategories().isEmpty()) {
            parts.add("符合" + String.join("、", intent.getCategories()) + "偏好");
        }
        if (intent.getMealTime() != null) {
            parts.add("适合" + intent.getMealTime());
        }
        if (rating != null) {
            parts.add("评分 " + rating.avgRating() + "（" + rating.reviewCount() + " 条）");
        }

        int sales = salesOf(product);
        if (parts.isEmpty()) {
            parts.add("近期销量 " + sales + " 份，同学复购多");
        } else if (sales > 0) {
            parts.add("销量 " + sales + " 份");
        }
        // 按完整片段累加，避免在括号中间硬截断（如“评分 4.3（3”）
        StringBuilder reason = new StringBuilder();
        for (String part : parts) {
            if (reason.length() == 0) {
                reason.append(part);
            } else if (reason.length() + 1 + part.length() <= 40) {
                reason.append('，').append(part);
            } else {
                break;
            }
        }
        if (reason.length() == 0 && !parts.isEmpty()) {
            reason.append(parts.get(0), 0, Math.min(40, parts.get(0).length()));
        }
        return reason.toString();
    }

    private String ruleReply(List<AiRecommendation> products, AiIntent intent, boolean relaxed) {
        if (products.isEmpty()) {
            if (intent.isAvoidSpicy()) {
                return "没找到符合“不辣”要求的在售菜品，可以换个口味或看看其他店铺。";
            }
            return "暂时没找到符合条件的在售菜品，可以放宽预算或换个关键词再试试。";
        }
        // 跨店推荐时带上店铺名，方便用户区分；单店时只列菜名
        Set<String> shopNames = products.stream()
                .map(AiRecommendation::getShopName)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        String names = products.stream()
                .map(p -> shopNames.size() > 1 ? p.getShopName() + " 的 " + p.getName() : p.getName())
                .collect(Collectors.joining("、"));
        if (relaxed) {
            return "没有完全符合的，先按口味和口碑给你挑了：" + names
                    + "。都在售且有库存，可以直接加入购物车。";
        }
        return "按你的要求挑了 " + names + "。都在售且有库存，可以直接加入购物车。";
    }

    private Map<Long, String> loadCategoryNames(List<Product> products) {
        List<Long> ids = products.stream()
                .map(Product::getCategoryId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> names = new HashMap<>();
        for (Category category : categoryMapper.selectBatchIds(ids)) {
            names.put(category.getId(), category.getName());
        }
        return names;
    }

    private Map<Long, String> loadShopNames(List<Product> products) {
        List<Long> ids = products.stream()
                .map(Product::getShopId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> names = new HashMap<>();
        for (Shop shop : shopMapper.selectBatchIds(ids)) {
            names.put(shop.getId(), shop.getShopName());
        }
        return names;
    }

    private int salesOf(Product product) {
        return product.getSales() == null ? 0 : product.getSales();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    /** 打分结果：tokenScore 参与命中判定，score 含时段/评分加权用于排序 */
    record Scored(Product product, int score, int tokenScore) {
    }

    private record RankResult(List<Product> products, boolean matched) {
    }
}
