package com.campus.takeout.ai.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 推荐候选菜品。id/名称/价格等全部来自数据库，前端只负责展示与加购。
 */
@Data
public class AiRecommendation {

    private Long id;

    private String name;

    private BigDecimal price;

    private String description;

    private String image;

    private Long shopId;

    private String shopName;

    private String categoryName;

    /** 平均评分（1-5，来自 review 聚合；null 表示暂无评价） */
    private Double rating;

    /** 评价条数（无评价时为 null） */
    private Long reviewCount;

    /** 加购数量：来自用户意图（“两份”），未提及时为 1 */
    private Integer quantity;

    /** 辣度：0不辣 1微辣 2中辣 3超辣 */
    private Integer spicyLevel;

    /** 推荐理由：优先由大模型基于候选组织，失败时用规则文案 */
    private String reason;
}
