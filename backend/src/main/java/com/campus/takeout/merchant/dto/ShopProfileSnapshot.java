package com.campus.takeout.merchant.dto;

import com.campus.takeout.shop.entity.Shop;
import lombok.Data;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 店铺资料快照：用于修改申请的前后对比与管理员审核后的正式资料更新。
 */
@Data
public class ShopProfileSnapshot {

    private String shopName;

    private String description;

    private String logo;

    private String address;

    private BigDecimal deliveryFee;

    private Boolean deliveryEnabled;

    private Boolean pickupEnabled;

    public static ShopProfileSnapshot fromShop(Shop shop) {
        ShopProfileSnapshot snapshot = new ShopProfileSnapshot();
        if (shop == null) {
            return snapshot;
        }
        snapshot.setShopName(trimOrEmpty(shop.getShopName()));
        snapshot.setDescription(trimOrEmpty(shop.getDescription()));
        snapshot.setLogo(trimOrEmpty(shop.getLogo()));
        snapshot.setAddress(trimOrEmpty(shop.getAddress()));
        snapshot.setDeliveryFee(normalizeFee(shop.getDeliveryFee()));
        snapshot.setDeliveryEnabled(Boolean.TRUE.equals(shop.getDeliveryEnabled()));
        snapshot.setPickupEnabled(Boolean.TRUE.equals(shop.getPickupEnabled()));
        return snapshot;
    }

    public static String trimOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    public static BigDecimal normalizeFee(BigDecimal fee) {
        return (fee == null ? BigDecimal.ZERO : fee).setScale(2, RoundingMode.HALF_UP);
    }
}
