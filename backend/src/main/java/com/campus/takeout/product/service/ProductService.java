package com.campus.takeout.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
 * 只返回 status=1 的在售菜品，下架菜品对端上不可见。
 */
@Service
public class ProductService {

    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;
    private final ShopService shopService;

    public ProductService(ProductMapper productMapper, CategoryMapper categoryMapper, ShopService shopService) {
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.shopService = shopService;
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
        return product;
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
