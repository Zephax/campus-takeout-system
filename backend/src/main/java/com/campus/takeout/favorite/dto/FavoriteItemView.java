package com.campus.takeout.favorite.dto;

import com.campus.takeout.product.entity.Product;
import com.campus.takeout.shop.entity.Shop;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 收藏列表项视图。店铺收藏填充 shop，菜品收藏填充 product 及其所属店铺名。
 */
@Data
public class FavoriteItemView {

    /** 收藏记录 id */
    private Long id;

    /** SHOP / PRODUCT */
    private String targetType;

    private Long targetId;

    private LocalDateTime createTime;

    /** SHOP 收藏时填充 */
    private Shop shop;

    /** PRODUCT 收藏时填充 */
    private Product product;

    /** PRODUCT 收藏时填充：所属店铺名 */
    private String productShopName;
}