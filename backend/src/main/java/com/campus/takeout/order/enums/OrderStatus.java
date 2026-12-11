package com.campus.takeout.order.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * 订单状态机：PENDING_PAYMENT -> PENDING_ACCEPT -> PREPARING -> COMPLETED。
 * 待支付可取消（CANCELLED），待接单可被商家拒单（REJECTED）。
 * <p>
 * 数据库 orders.order_status 存 code（VARCHAR），@EnumValue 告诉 MyBatis-Plus 用 code 落库，
 * @JsonValue 保证接口输出也是同一套字符串，前后端与数据库取值完全一致。
 */
public enum OrderStatus {

    PENDING_PAYMENT("待支付"),
    PENDING_ACCEPT("待接单"),
    PREPARING("制作中"),
    COMPLETED("已完成"),
    CANCELLED("已取消"),
    REJECTED("商家拒单");

    @EnumValue
    private final String code;

    private final String label;

    OrderStatus(String label) {
        this.code = name();
        this.label = label;
    }

    @JsonValue
    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }
}
