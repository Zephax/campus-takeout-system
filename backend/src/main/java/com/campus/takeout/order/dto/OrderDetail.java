package com.campus.takeout.order.dto;

import com.campus.takeout.order.entity.OrderItem;
import com.campus.takeout.order.entity.Orders;
import com.campus.takeout.order.enums.OrderStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单详情视图：订单主表字段 + 店铺名称 + 商品快照明细。
 */
@Data
public class OrderDetail {

    private Long id;

    private String orderNo;

    private Long shopId;

    private String shopName;

    private BigDecimal totalAmount;

    private BigDecimal deliveryFee;

    private BigDecimal payAmount;

    /** DELIVERY / PICKUP */
    private String deliveryType;

    private String address;

    private String remark;

    private OrderStatus orderStatus;

    /** UNPAID / PAID */
    private String payStatus;

    private LocalDateTime createTime;

    private LocalDateTime payTime;

    private List<OrderItem> items;

    public static OrderDetail from(Orders order, String shopName, List<OrderItem> items) {
        OrderDetail detail = new OrderDetail();
        detail.setId(order.getId());
        detail.setOrderNo(order.getOrderNo());
        detail.setShopId(order.getShopId());
        detail.setShopName(shopName);
        detail.setTotalAmount(order.getTotalAmount());
        detail.setDeliveryFee(order.getDeliveryFee());
        detail.setPayAmount(order.getPayAmount());
        detail.setDeliveryType(order.getDeliveryType());
        detail.setAddress(order.getAddress());
        detail.setRemark(order.getRemark());
        detail.setOrderStatus(order.getOrderStatus());
        detail.setPayStatus(order.getPayStatus());
        detail.setCreateTime(order.getCreateTime());
        detail.setPayTime(order.getPayTime());
        detail.setItems(items);
        return detail;
    }
}
