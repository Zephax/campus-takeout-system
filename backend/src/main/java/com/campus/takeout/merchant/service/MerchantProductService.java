package com.campus.takeout.merchant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.cart.entity.CartItem;
import com.campus.takeout.cart.mapper.CartItemMapper;
import com.campus.takeout.category.entity.Category;
import com.campus.takeout.category.mapper.CategoryMapper;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.merchant.dto.ProductSaveRequest;
import com.campus.takeout.merchant.entity.Merchant;
import com.campus.takeout.merchant.mapper.MerchantMapper;
import com.campus.takeout.product.entity.Product;
import com.campus.takeout.product.mapper.ProductMapper;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import com.campus.takeout.shop.service.ShopAccessService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 商家端 - 菜品管理。
 * <p>
 * 归属规则：JWT userId → merchant（商家主体已审核通过）→ shop（店铺）→ product。
 * 所有菜品操作都绑定到当前商家自己的店铺，禁止越权操作其他商家的菜品。
 * 金额 BigDecimal / stock / spicyLevel 一律由后端校验，不信任前端传入值。
 */
@Service
public class MerchantProductService {

    private final MerchantMapper merchantMapper;
    private final ShopMapper shopMapper;
    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;
    private final CartItemMapper cartItemMapper;
    private final ShopAccessService shopAccessService;

    public MerchantProductService(MerchantMapper merchantMapper,
                                  ShopMapper shopMapper,
                                  ProductMapper productMapper,
                                  CategoryMapper categoryMapper,
                                  CartItemMapper cartItemMapper,
                                  ShopAccessService shopAccessService) {
        this.merchantMapper = merchantMapper;
        this.shopMapper = shopMapper;
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.cartItemMapper = cartItemMapper;
        this.shopAccessService = shopAccessService;
    }

    private static final long MAX_PAGE_SIZE = 50;

    /**
     * 分页查询当前商家店铺的菜品，支持名称关键字与上下架状态过滤。
     */
    public Page<Product> page(Long userId, String keyword, Integer status, long page, long size) {
        Shop shop = requireOwnShop(userId);
        long current = page < 1 ? 1 : page;
        long pageSize = size < 1 ? 10 : Math.min(size, MAX_PAGE_SIZE);

        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<Product>()
                .eq(Product::getShopId, shop.getId())
                .like(StringUtils.hasText(keyword), Product::getName,
                        StringUtils.hasText(keyword) ? keyword.trim() : null)
                .eq(status != null, Product::getStatus, status)
                .orderByDesc(Product::getId);

        Page<Product> productPage = productMapper.selectPage(new Page<>(current, pageSize), wrapper);
        fillCategoryName(productPage.getRecords());
        return productPage;
    }

    /**
     * 新增菜品。
     */
    @Transactional
    public Product create(Long userId, ProductSaveRequest request) {
        Shop shop = requireOwnShop(userId);
        requireOwnCategory(shop.getId(), request.getCategoryId());

        Product product = new Product();
        product.setShopId(shop.getId());
        product.setCategoryId(request.getCategoryId());
        product.setName(request.getName() == null ? null : request.getName().trim());
        product.setDescription(request.getDescription());
        product.setImage(request.getImage());
        product.setSpicyLevel(request.getSpicyLevel() == null ? Product.SPICY_NONE : request.getSpicyLevel());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setSales(0);
        product.setStatus(request.getStatus() == null ? Product.STATUS_ON_SHELF : request.getStatus());

        productMapper.insert(product);
        fillCategoryName(List.of(product));
        return product;
    }

    /**
     * 修改菜品（仅当前商家店铺内的菜品）。
     */
    @Transactional
    public Product update(Long userId, Long id, ProductSaveRequest request) {
        Shop shop = requireOwnShop(userId);
        Product product = requireOwnProduct(shop.getId(), id);
        requireOwnCategory(shop.getId(), request.getCategoryId());

        product.setCategoryId(request.getCategoryId());
        product.setName(request.getName() == null ? null : request.getName().trim());
        product.setDescription(request.getDescription());
        product.setImage(request.getImage());
        product.setSpicyLevel(request.getSpicyLevel() == null ? Product.SPICY_NONE : request.getSpicyLevel());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        if (request.getStatus() != null) {
            product.setStatus(request.getStatus());
        }

        productMapper.updateById(product);
        fillCategoryName(List.of(product));
        return product;
    }

    /**
     * 上下架（仅当前商家店铺内的菜品）。
     */
    @Transactional
    public Product updateStatus(Long userId, Long id, Integer status) {
        Shop shop = requireOwnShop(userId);
        requireOwnProduct(shop.getId(), id);

        if (status != null && (status == Product.STATUS_ON_SHELF || status == Product.STATUS_OFF_SHELF)) {
            productMapper.update(null, new LambdaUpdateWrapper<Product>()
                    .eq(Product::getId, id)
                    .eq(Product::getShopId, shop.getId())
                    .set(Product::getStatus, status));
        }
        Product product = productMapper.selectById(id);
        fillCategoryName(List.of(product));
        return product;
    }

    /**
     * 删除菜品（仅当前商家店铺内的菜品）。
     * <p>
     * 采用物理删除：订单明细（order_item）保存下单时的名称/图片/价格快照，
     * 历史订单不受影响；购物车明细同步清理，避免残留悬空引用。
     */
    @Transactional
    public void delete(Long userId, Long id) {
        Shop shop = requireOwnShop(userId);
        requireOwnProduct(shop.getId(), id);

        productMapper.deleteById(id);
        cartItemMapper.delete(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getProductId, id));
    }

    /**
     * 按当前登录用户解析出归属店铺并校验存在性。
     */
    private Shop requireOwnShop(Long userId) {
        Merchant merchant = shopAccessService.requireApprovedMerchant(userId);
        Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>()
                .eq(Shop::getMerchantId, merchant.getId())
                .last("LIMIT 1"));
        if (shop == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "当前商家尚未创建店铺");
        }
        return shop;
    }

    /**
     * 校验菜品归属：之前店铺内的菜品才允许操作。
     */
    private Product requireOwnProduct(Long shopId, Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null || !shopId.equals(product.getShopId())) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "菜品不存在或无权操作");
        }
        return product;
    }

    /**
     * 校验分类归属：只能使用自己店铺下的分类。
     */
    private void requireOwnCategory(Long shopId, Long categoryId) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null || !shopId.equals(category.getShopId())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请选择当前店铺下的分类");
        }
    }

    /**
     * 联查分类名，仅填充展示字段。
     */
    private void fillCategoryName(List<Product> products) {
        if (products == null || products.isEmpty()) {
            return;
        }
        List<Long> categoryIds = products.stream()
                .map(Product::getCategoryId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (categoryIds.isEmpty()) {
            return;
        }
        Map<Long, Category> categoryMap = categoryMapper.selectBatchIds(categoryIds).stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));
        for (Product product : products) {
            Category category = categoryMap.get(product.getCategoryId());
            product.setCategoryName(category == null ? null : category.getName());
        }
    }
}