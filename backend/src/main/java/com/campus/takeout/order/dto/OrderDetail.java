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

    /** 商家接单时间 */
    private LocalDateTime acceptTime;

    /** 开始制作时间 */
    private LocalDateTime prepareTime;

    /** 出餐完成时间 */
    private LocalDateTime finishTime;

    /** 用户确认完成时间，为空表示未确认 */
    private LocalDateTime confirmTime;

    /** 是否已评价（该订单存在评价记录） */
    private Boolean reviewed;

    /** 商家拒单原因 */
    private String rejectReason;

    /** 下单顾客昵称（商家视角展示，取自 sys_user.nickname） */
    private String receiverName;

    /** 下单顾客手机号（商家视角展示，取自 sys_user.phone，已脱敏） */
    private String receiverPhone;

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
        detail.setAcceptTime(order.getAcceptTime());
        detail.setPrepareTime(order.getPrepareTime());
        detail.setFinishTime(order.getFinishTime());
        detail.setConfirmTime(order.getConfirmTime());
        detail.setReviewed(false);
        detail.setRejectReason(order.getRejectReason());
        detail.setItems(items);
        return detail;
    }
}