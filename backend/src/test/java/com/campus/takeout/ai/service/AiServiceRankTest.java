package com.campus.takeout.ai.service;

import com.campus.takeout.ai.config.AiProperties;
import com.campus.takeout.ai.mapper.AiChatLogMapper;
import com.campus.takeout.ai.mapper.AiReviewMapper;
import com.campus.takeout.category.mapper.CategoryMapper;
import com.campus.takeout.product.entity.Product;
import com.campus.takeout.product.mapper.ProductMapper;
import com.campus.takeout.shop.mapper.ShopMapper;
import com.campus.takeout.shop.service.ShopAccessService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * 跨店铺推荐多样性重排单测。
 */
class AiServiceRankTest {

    private AiService aiService;

    @BeforeEach
    void setUp() {
        aiService = new AiService(
                mock(ProductMapper.class), mock(CategoryMapper.class), mock(ShopMapper.class),
                new AiIntentParser(), mock(AiLlmClient.class), mock(LlmIntentExtractor.class),
                mock(AiChatLogMapper.class), new AiProperties(), new ObjectMapper(), mock(AiReviewMapper.class),
                mock(ShopAccessService.class));
    }

    private AiService.Scored scored(long id, long shopId, int score) {
        Product product = new Product();
        product.setId(id);
        product.setShopId(shopId);
        return new AiService.Scored(product, score, score);
    }

    @Test
    void diversifyAlternatesShops() {
        // 店1、店2、店3 各有两个候选（已按得分降序传入）
        List<AiService.Scored> input = List.of(
                scored(1, 1, 9), scored(2, 1, 8),
                scored(3, 2, 7), scored(4, 2, 6),
                scored(5, 3, 5), scored(6, 3, 4));

        List<AiService.Scored> result = aiService.diversifyByShop(input);
        // 第一轮取各店第一：1、3、5；第二轮取各店第二：2、4、6
        assertThat(result.stream().map(s -> s.product().getId()).toList())
                .containsExactly(1L, 3L, 5L, 2L, 4L, 6L);
    }

    @Test
    void diversifyKeepsSingleShopOrder() {
        List<AiService.Scored> input = List.of(scored(1, 1, 9), scored(2, 1, 8), scored(3, 1, 7));
        List<AiService.Scored> result = aiService.diversifyByShop(input);
        assertThat(result.stream().map(s -> s.product().getId()).toList()).containsExactly(1L, 2L, 3L);
    }

    @Test
    void diversifyHandlesUnevenShopSizes() {
        List<AiService.Scored> input = List.of(
                scored(1, 1, 9), scored(2, 1, 8), scored(3, 1, 7),
                scored(4, 2, 6));

        List<AiService.Scored> result = aiService.diversifyByShop(input);
        // 店1 三个、店2 一个：轮转后 1,4,2,3
        assertThat(result.stream().map(s -> s.product().getId()).toList())
                .containsExactly(1L, 4L, 2L, 3L);
    }

    @Test
    void diversifyEmptyList() {
        assertThat(aiService.diversifyByShop(List.of())).isEmpty();
    }
}
