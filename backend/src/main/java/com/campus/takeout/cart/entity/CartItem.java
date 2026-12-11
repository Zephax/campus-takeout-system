package com.campus.takeout.cart.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 购物车商品明细。对应 docs/database.sql 的 cart_item。
 * 同一购物车内同一菜品只保留一行，重复添加时累加数量（由 CartService 保证）。
 */
@Data
@TableName("cart_item")
public class CartItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long cartId;

    private Long productId;

    private Integer quantity;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
