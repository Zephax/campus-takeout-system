package com.campus.takeout.statistics.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 销售趋势的一天。date 为 MM-dd，前端直接作为 X 轴。
 */
@Data
public class SalesPoint {

    private String date;

    private BigDecimal salesAmount = BigDecimal.ZERO;

    private Long orderCount = 0L;
}
