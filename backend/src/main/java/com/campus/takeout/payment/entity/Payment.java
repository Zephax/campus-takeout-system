package com.campus.takeout.payment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 模拟支付记录。对应 docs/database.sql 的 payment。
 */
@Data
@TableName("payment")
public class Payment {

    public static final String METHOD_MOCK = "MOCK";

    public static final String STATUS_SUCCESS = "SUCCESS";

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    /** 支付流水号，唯一 */
    private String paymentNo;

    /** 支付金额，取自订单 pay_amount，不接受前端传入 */
    private BigDecimal amount;

    /** MOCK */
    private String paymentMethod;

    /** SUCCESS / FAILED */
    private String paymentStatus;

    private LocalDateTime payTime;

    private LocalDateTime createTime;
}
