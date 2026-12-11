package com.campus.takeout.statistics.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 热销菜品聚合行：sales 为销量（件数），amount 为销售额。
 */
@Data
public class HotProduct {

    private Long productId;

    private String name;

    private Long sales = 0L;

    private BigDecimal amount = BigDecimal.ZERO;
}
