package com.campus.takeout.product.service;

import java.util.Map;

/**
 * 菜品名称到本地美食图片的精确映射。
 * <p>
 * 供后端初始化菜单模板时使用，图片文件位于前端 public/images/products/ 目录。
 * 仅对已有对应素材的菜品返回图片路径，未命中的菜名返回 null，由前端展示默认占位图，
 * 不使用其他菜品图片代替。
 */
public final class ProductImageCatalog {

    private static final String PREFIX = "/images/products/";

    private static final String SHIITAKE_EGG_RICE = PREFIX + "staples/shiitake-egg-rice.webp";
    private static final String FISH_FRAGRANT_PORK_RICE = PREFIX + "staples/fish-fragrant-pork-rice.webp";
    private static final String BEEF_NOODLES = PREFIX + "noodles/beef-noodles.webp";
    private static final String BEIJING_FRIED_SAUCE_NOODLES = PREFIX + "noodles/beijing-fried-sauce-noodles.webp";
    private static final String KUNG_PAO_CHICKEN = PREFIX + "stir-fry/kung-pao-chicken.webp";
    private static final String SIGNATURE_HOT_POT = PREFIX + "stir-fry/signature-spicy-hot-pot.webp";
    private static final String LUNCHEON_MEAT_SIDE = PREFIX + "stir-fry/luncheon-meat-side.webp";
    private static final String LOTUS_ROOT_SIDE = PREFIX + "stir-fry/lotus-root-side.webp";
    private static final String CHICKEN_BREAST_SALAD = PREFIX + "light-meals/chicken-breast-salad.webp";
    private static final String AVOCADO_QUINOA_SALAD = PREFIX + "light-meals/avocado-quinoa-salad.webp";
    private static final String CHICKEN_CUTLET = PREFIX + "snacks/chicken-cutlet.webp";
    private static final String POPCORN_CHICKEN = PREFIX + "snacks/popcorn-chicken.webp";
    private static final String FRIES = PREFIX + "snacks/fries.webp";
    private static final String CHICKEN_WINGS = PREFIX + "snacks/chicken-wings.webp";
    private static final String BUBBLE_MILK_TEA = PREFIX + "drinks/bubble-milk-tea.webp";
    private static final String LEMON_WATER = PREFIX + "drinks/lemon-water.webp";
    private static final String ICED_SOUR_PLUM_DRINK = PREFIX + "drinks/iced-sour-plum-drink.webp";

    private static final Map<String, String> BY_NAME = Map.ofEntries(
            // 盖浇饭·快餐
            Map.entry("香菇滑鸡饭", SHIITAKE_EGG_RICE),
            Map.entry("鱼香肉丝饭", FISH_FRAGRANT_PORK_RICE),
            Map.entry("宫保鸡丁饭", KUNG_PAO_CHICKEN),
            Map.entry("酸梅汤", ICED_SOUR_PLUM_DRINK),
            Map.entry("冰镇柠檬水", LEMON_WATER),
            // 面食
            Map.entry("兰州牛肉面", BEEF_NOODLES),
            Map.entry("红烧牛肉面", BEEF_NOODLES),
            Map.entry("炸酱面", BEIJING_FRIED_SAUCE_NOODLES),
            Map.entry("酸梅汁", ICED_SOUR_PLUM_DRINK),
            // 麻辣香锅·麻辣烫
            Map.entry("麻辣香锅套餐", SIGNATURE_HOT_POT),
            Map.entry("午餐肉", LUNCHEON_MEAT_SIDE),
            Map.entry("藕片", LOTUS_ROOT_SIDE),
            Map.entry("冰镇酸梅汤", ICED_SOUR_PLUM_DRINK),
            // 轻食沙拉
            Map.entry("香煎鸡胸沙拉", CHICKEN_BREAST_SALAD),
            Map.entry("黑椒鸡胸沙拉", CHICKEN_BREAST_SALAD),
            Map.entry("牛油果谷物碗", AVOCADO_QUINOA_SALAD),
            // 饮品甜品
            Map.entry("珍珠奶茶", BUBBLE_MILK_TEA),
            // 小吃炸物
            Map.entry("脆皮炸鸡排", CHICKEN_CUTLET),
            Map.entry("香辣鸡米花", POPCORN_CHICKEN),
            Map.entry("黄金薯条", FRIES),
            Map.entry("蜜汁烤鸡翅", CHICKEN_WINGS)
    );

    private ProductImageCatalog() {
    }

    public static String imageOf(String productName) {
        if (productName == null) {
            return null;
        }
        return BY_NAME.get(productName.trim());
    }
}
