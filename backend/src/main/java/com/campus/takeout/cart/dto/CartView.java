package com.campus.takeout.cart.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 购物车视图：一个用户 + 一个店铺的购物车。
 * 用户可能在多家店铺各有购物车，GET /api/cart 返回该列表。
 */
@Data
public class CartView {

    private Long cartId;

    private Long shopId;

    private String shopName;

    /** 店铺营业状态：OPEN / CLOSED，结算前由前端提示 */
    private String businessStatus;

    private Boolean deliveryEnabled;

    private Boolean pickupEnabled;

    private BigDecimal deliveryFee;

    private Integer totalQuantity;

    /** 商品金额合计，不含配送费；最终实付以下单接口返回为准 */
    private BigDecimal totalAmount;

    private List<CartItemView> items;
}
