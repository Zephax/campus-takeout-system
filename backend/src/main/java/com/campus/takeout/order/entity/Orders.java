package com.campus.takeout.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.campus.takeout.order.enums.OrderStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 订单主表实体。对应 docs/database.sql 的 orders（order 是 SQL 关键字，故类名用 Orders）。
 */
@Data
@TableName("orders")
public class Orders {

    public static final String DELIVERY_TYPE_DELIVERY = "DELIVERY";
    public static final String DELIVERY_TYPE_PICKUP = "PICKUP";

    public static final String PAY_STATUS_UNPAID = "UNPAID";
    public static final String PAY_STATUS_PAID = "PAID";

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 订单号（分类字母+当日序号，如 A12），与 orderDate 组成唯一键 */
    private String orderNo;

    /** 下单日期，订单号序号按天清零 */
    private LocalDate orderDate;

    private Long userId;

    private Long shopId;

    /** 商品总额 = Σ(order_item.subtotal)，后端计算 */
    private BigDecimal totalAmount;

    /** 配送费，到店自取为 0 */
    private BigDecimal deliveryFee;

    /** 实付金额 = 商品总额 + 配送费 */
    private BigDecimal payAmount;

    /** DELIVERY / PICKUP */
    private String deliveryType;

    /** 配送地址，自取时为空 */
    private String address;

    private String remark;

    private OrderStatus orderStatus;

    /** UNPAID / PAID */
    private String payStatus;

    private LocalDateTime createTime;

    private LocalDateTime payTime;

    /** 商家接单时间；「已接单」不是独立状态，用该字段区分待接单/已接单 */
    private LocalDateTime acceptTime;

    /** 开始制作时间 */
    private LocalDateTime prepareTime;

    /** 出餐完成时间 */
    private LocalDateTime finishTime;

    /** 用户确认完成时间，为空表示未确认 */
    private LocalDateTime confirmTime;

    /** 商家拒单原因 */
    private String rejectReason;

    private LocalDateTime updateTime;
}