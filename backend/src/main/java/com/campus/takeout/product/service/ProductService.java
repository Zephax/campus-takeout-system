package com.campus.takeout.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.takeout.ai.mapper.AiReviewMapper;
import com.campus.takeout.category.entity.Category;
import com.campus.takeout.category.mapper.CategoryMapper;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.product.entity.Product;
import com.campus.takeout.product.mapper.ProductMapper;
import com.campus.takeout.shop.service.ShopService;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 菜品查询业务（学生端只读）。
 * 只返回 status=1 的在售菜品，下架菜品对端上不可见；同时附带 review 表聚合出的评分与评价数。
 */
@Service
public class ProductService {

    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;
    private final ShopService shopService;
    private final AiReviewMapper aiReviewMapper;

    public ProductService(ProductMapper productMapper, CategoryMapper categoryMapper, ShopService shopService,
                          AiReviewMapper aiReviewMapper) {
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.shopService = shopService;
        this.aiReviewMapper = aiReviewMapper;
    }

    /**
     * 指定店铺的在售菜品列表，可按分类过滤。
     * 排序规则：先按分类 sort，再按菜品 id；无分类或分类已停用的菜品排在最后。
     */
    public List<Product> listOnShelfByShop(Long shopId, Long categoryId) {
        // 店铺不存在时直接 404，避免返回空列表掩盖参数错误
        shopService.getById(shopId);

        List<Product> products = productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getShopId, shopId)
                .eq(Product::getStatus, Product.STATUS_ON_SHELF)
                .eq(categoryId != null, Product::getCategoryId, categoryId)
                .orderByAsc(Product::getId));

        Map<Long, Integer> categoryOrder = enabledCategoryOrder(shopId);
        products.sort(Comparator
                .comparingInt((Product product) ->
                        categoryOrder.getOrDefault(product.getCategoryId(), Integer.MAX_VALUE))
                .thenComparing(Product::getId));
        attachRatings(products);
        return products;
    }

    /**
     * 在售菜品详情；不存在或已下架统一返回 404，避免暴露下架菜品信息。
     */
    public Product getOnShelf(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null
                || !Integer.valueOf(Product.STATUS_ON_SHELF).equals(product.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        // 所属店铺不可见（强制关闭/商家未通过审核或账号停用）时，菜品详情同样不可见；商家自行打烊仍可浏览
        shopService.getById(product.getShopId());
        attachRatings(List.of(product));
        return product;
    }

    /**
     * 批量填充菜品评分与评价数（来源 review 表按 product_id 聚合）；无评价时字段保持为空。
     */
    private void attachRatings(List<Product> products) {
        if (products.isEmpty()) {
            return;
        }
        List<Long> ids = products.stream().map(Product::getId).toList();
        Map<Long, AiReviewMapper.RatingRow> ratingMap = new HashMap<>();
        for (AiReviewMapper.RatingRow row : aiReviewMapper.selectProductRatingsByIds(ids)) {
            ratingMap.put(row.productId(), row);
        }
        for (Product product : products) {
            AiReviewMapper.RatingRow row = ratingMap.get(product.getId());
            if (row != null) {
                product.setAvgRating(row.avgRating());
                product.setReviewCount(row.reviewCount());
            }
        }
    }

    /** 分类 id -> 排序下标，只统计启用分类 */
    private Map<Long, Integer> enabledCategoryOrder(Long shopId) {
        List<Category> categories = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .eq(Category::getShopId, shopId)
                .eq(Category::getStatus, Category.STATUS_ENABLED)
                .orderByAsc(Category::getSort)
                .orderByAsc(Category::getId));

        Map<Long, Integer> order = new HashMap<>();
        for (int i = 0; i < categories.size(); i++) {
            order.put(categories.get(i).getId(), i);
        }
        return order;
    }
}
