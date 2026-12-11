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

    /** 推荐理由：优先由大模型基于候选组织，失败时用规则文案 */
    private String reason;
}
