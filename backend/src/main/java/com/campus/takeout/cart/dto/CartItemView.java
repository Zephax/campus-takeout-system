package com.campus.takeout.cart.dto;

import com.campus.takeout.cart.entity.CartItem;
import com.campus.takeout.product.entity.Product;
import lombok.Data;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 购物车商品视图：购物车明细 + 菜品实时信息。
 * 单价、库存、状态取数据库当前值，小计由后端计算，供前端展示"已下架/库存不足"提示。
 */
@Data
public class CartItemView {

    private Long itemId;

    private Long productId;

    private String productName;

    private String image;

    private BigDecimal price;

    private Integer quantity;

    /** 小计 = 单价 × 数量，保留两位小数 */
    private BigDecimal subtotal;

    private Integer stock;

    /** 菜品当前状态：1 上架 0 下架 */
    private Integer status;

    public static CartItemView from(CartItem item, Product product) {
        CartItemView view = new CartItemView();
        view.setItemId(item.getId());
        view.setProductId(item.getProductId());
        view.setQuantity(item.getQuantity());
        if (product != null) {
            view.setProductName(product.getName());
            view.setImage(product.getImage());
            view.setPrice(product.getPrice());
            view.setStock(product.getStock());
            view.setStatus(product.getStatus());
            view.setSubtotal(product.getPrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP));
        }
        return view;
    }
}
