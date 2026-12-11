package com.campus.takeout.statistics.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 商家经营概览。字段与前端商家首页的统计卡片一一对应。
 * <p>
 * todaySales / todayOrders 只统计今天创建的订单；todayOrders 含待支付，但排除已取消/已拒单；
 * todaySales 只统计已支付；pendingOrders / completedOrders 为当前全量状态数量。
 */
@Data
public class MerchantOverview {

    private BigDecimal todaySales = BigDecimal.ZERO;

    private Long todayOrders = 0L;

    private Long pendingOrders = 0L;

    private Long completedOrders = 0L;

    /** 按已支付订单的销量合计取第一名；无数据时为 "--" */
    private String hotProductName = "--";
}
