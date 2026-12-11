package com.campus.takeout.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.campus.takeout.order.enums.OrderStatus;
import lombok.Data;

import java.math.BigDecimal;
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

    /** 订单号，唯一，由后端生成 */
    private String orderNo;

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

    private LocalDateTime updateTime;
}
