package com.campus.takeout.merchant.dto;

import com.campus.takeout.category.entity.Category;
import com.campus.takeout.product.entity.Product;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商家端店铺视图：店铺基础信息 + 差异化菜单（分类与菜品）。
 * <p>
 * shopType 不落库，创建时来自请求；读取店铺时由菜单模板注册表按菜名反查，反查不到时为 null。
 * </p>
 */
@Data
public class ShopView {

    private Long id;

    private String shopName;

    /** 店铺类型编码：RICE / NOODLE / MALATANG / LIGHT / DRINK / SNACK */
    private String shopType;

    private String description;

    private String logo;

    private String address;

    /** OPEN 营业中 / CLOSED 打烊 */
    private String businessStatus;

    /** NORMAL 正常 / FORCE_CLOSED 管理员强制关闭 */
    private String adminControlStatus;

    private String adminControlReason;

    private Boolean deliveryEnabled;

    private Boolean pickupEnabled;

    private BigDecimal deliveryFee;

    private List<Category> categories;

    private List<Product> products;
}