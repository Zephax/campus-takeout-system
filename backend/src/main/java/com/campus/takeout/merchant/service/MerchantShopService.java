package com.campus.takeout.merchant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.takeout.category.entity.Category;
import com.campus.takeout.category.mapper.CategoryMapper;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.merchant.dto.CreateShopRequest;
import com.campus.takeout.merchant.dto.ShopTypeOption;
import com.campus.takeout.merchant.dto.ShopUpdateRequest;
import com.campus.takeout.merchant.dto.ShopView;
import com.campus.takeout.merchant.entity.Merchant;
import com.campus.takeout.merchant.mapper.MerchantMapper;
import com.campus.takeout.merchant.menu.MenuTemplate;
import com.campus.takeout.merchant.menu.MenuTemplateRegistry;
import com.campus.takeout.product.entity.Product;
import com.campus.takeout.product.mapper.ProductMapper;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 商家端店铺业务：创建店铺（按店铺类型初始化差异化菜单）、查询自己的店铺、开关自己的店铺。
 * <p>
 * 登录态由 AuthInterceptor 写入 request attribute，业务层不信任任何前端传入的身份信息；
 * 所有业务错误均抛出 code=400 的 BusinessException，由 GlobalExceptionHandler 统一返回。
 * </p>
 */
@Service
public class MerchantShopService {

    /** 配送费默认值：请求未传时为 3 元 */
    private static final BigDecimal DEFAULT_DELIVERY_FEE = new BigDecimal("3.00");

    /** 新建菜品默认库存 */
    private static final int DEFAULT_STOCK = 100;

    /** 占位图模板：{主色调}、{菜品名（URL 编码）} */
    private static final String PLACEHOLDER_IMAGE = "https://placehold.co/300x300/%s?text=%s";

    private final MerchantMapper merchantMapper;
    private final ShopMapper shopMapper;
    private final CategoryMapper categoryMapper;
    private final ProductMapper productMapper;
    private final MenuTemplateRegistry menuTemplateRegistry;

    public MerchantShopService(MerchantMapper merchantMapper, ShopMapper shopMapper, CategoryMapper categoryMapper,
                               ProductMapper productMapper, MenuTemplateRegistry menuTemplateRegistry) {
        this.merchantMapper = merchantMapper;
        this.shopMapper = shopMapper;
        this.categoryMapper = categoryMapper;
        this.productMapper = productMapper;
        this.menuTemplateRegistry = menuTemplateRegistry;
    }

    /**
     * 创建店铺：用 JWT userId 定位商家，校验审核状态与「一家店」约束后，
     * 在事务内插入店铺（初始 CLOSED，由商家后续自行开店）并按模板初始化分类与菜品。
     * 任意一步失败整体回滚，不会留下残缺数据。
     */
    @Transactional
    public ShopView create(Long userId, CreateShopRequest request) {
        Merchant merchant = findByUserId(userId);
        if (merchant == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请先完成商家注册");
        }
        if (!Merchant.AUDIT_APPROVED.equals(merchant.getAuditStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "商家尚未通过审核，暂不能创建店铺");
        }
        Long count = shopMapper.selectCount(new LambdaQueryWrapper<Shop>()
                .eq(Shop::getMerchantId, merchant.getId()));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "已创建过店铺，请勿重复提交");
        }
        MenuTemplate template = menuTemplateRegistry.resolve(request.getShopType());
        if (template == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "店铺类型不存在");
        }

        Shop shop = new Shop();
        shop.setMerchantId(merchant.getId());
        shop.setShopName(request.getShopName().trim());
        shop.setDescription(StringUtils.hasText(request.getDescription()) ? request.getDescription().trim() : null);
        shop.setAddress(request.getAddress().trim());
        shop.setBusinessStatus(Shop.STATUS_CLOSED);
        shop.setDeliveryEnabled(!Boolean.FALSE.equals(request.getDeliveryEnabled()));
        shop.setPickupEnabled(!Boolean.FALSE.equals(request.getPickupEnabled()));
        shop.setDeliveryFee(request.getDeliveryFee() == null ? DEFAULT_DELIVERY_FEE : request.getDeliveryFee());
        shopMapper.insert(shop);

        List<Category> categories = new ArrayList<>();
        List<Product> products = new ArrayList<>();
        int sort = 0;
        for (MenuTemplate.MenuCategory categorySeed : template.getCategories()) {
            Category category = new Category();
            category.setShopId(shop.getId());
            category.setName(categorySeed.name());
            category.setSort(++sort);
            category.setStatus(Category.STATUS_ENABLED);
            categoryMapper.insert(category);
            categories.add(category);

            for (MenuTemplate.MenuProduct productSeed : categorySeed.products()) {
                Product product = new Product();
                product.setShopId(shop.getId());
                product.setCategoryId(category.getId());
                product.setName(productSeed.name());
                product.setDescription(productSeed.description());
                product.setImage(placeholderImage(template.getPalette(), productSeed.name()));
                product.setPrice(productSeed.price());
                product.setStock(DEFAULT_STOCK);
                product.setSales(0);
                product.setStatus(Product.STATUS_ON_SHELF);
                productMapper.insert(product);
                products.add(product);
            }
        }
        return buildView(shop, template.getCode(), categories, products);
    }

    /**
     * 查询当前商家的店铺；尚未创建店铺时返回 null，不报错。
     */
    public ShopView getMyShop(Long userId) {
        Shop shop = findShopByUserId(userId);
        if (shop == null) {
            return null;
        }
        List<Category> categories = queryCategories(shop.getId());
        List<Product> products = queryProducts(shop.getId());
        return buildView(shop, inferShopType(products), categories, products);
    }

    /**
     * 商家开关自己的店铺；只允许操作 merchant_id 归属当前商家的店铺。
     * 目标值与当前值相同则幂等返回，不执行多余更新。
     */
    @Transactional
    public ShopView updateStatus(Long userId, String businessStatus) {
        if (!Shop.STATUS_OPEN.equals(businessStatus) && !Shop.STATUS_CLOSED.equals(businessStatus)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "营业状态不合法");
        }
        Shop shop = findShopByUserId(userId);
        if (shop == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "尚未创建店铺");
        }
        if (businessStatus.equals(shop.getBusinessStatus())) {
            return getMyShop(userId);
        }
        int rows = shopMapper.update(null, new LambdaUpdateWrapper<Shop>()
                .eq(Shop::getId, shop.getId())
                .ne(Shop::getBusinessStatus, businessStatus)
                .set(Shop::getBusinessStatus, businessStatus));
        if (rows == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "店铺营业状态已变更，请刷新后重试");
        }
        return getMyShop(userId);
    }

    /**
     * 编辑店铺基本资料（名称/简介/地址/配送费/配送与自取开关）。
     * 只允许修改 merchant_id 归属当前商家的店铺；配送与自取至少保留一种，
     * 否则店铺既无法配送也无法自取，订单无法履约。
     */
    @Transactional
    public ShopView update(Long userId, ShopUpdateRequest request) {
        Shop shop = findShopByUserId(userId);
        if (shop == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "尚未创建店铺");
        }
        boolean deliveryEnabled = request.getDeliveryEnabled() == null
                ? Boolean.TRUE.equals(shop.getDeliveryEnabled())
                : request.getDeliveryEnabled();
        boolean pickupEnabled = request.getPickupEnabled() == null
                ? Boolean.TRUE.equals(shop.getPickupEnabled())
                : request.getPickupEnabled();
        if (!deliveryEnabled && !pickupEnabled) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "至少需要支持配送或到店自取中的一种");
        }
        BigDecimal deliveryFee = request.getDeliveryFee() == null ? shop.getDeliveryFee() : request.getDeliveryFee();
        if (deliveryFee == null) {
            deliveryFee = DEFAULT_DELIVERY_FEE;
        }

        int rows = shopMapper.update(null, new LambdaUpdateWrapper<Shop>()
                .eq(Shop::getId, shop.getId())
                .set(Shop::getShopName, request.getShopName().trim())
                .set(Shop::getDescription, StringUtils.hasText(request.getDescription()) ? request.getDescription().trim() : null)
                .set(Shop::getAddress, request.getAddress().trim())
                .set(Shop::getDeliveryEnabled, deliveryEnabled)
                .set(Shop::getPickupEnabled, pickupEnabled)
                .set(Shop::getDeliveryFee, deliveryFee));
        if (rows == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "店铺不存在，请刷新后重试");
        }
        return getMyShop(userId);
    }

    /**
     * 可用店铺类型列表，供前端下拉选择。
     */
    public List<ShopTypeOption> listShopTypes() {
        return menuTemplateRegistry.options();
    }

    /**
     * 按菜名反查店铺类型；shopType 不落库，读取店铺时用于回填视图。
     */
    private String inferShopType(List<Product> products) {
        List<String> names = new ArrayList<>();
        for (Product product : products) {
            names.add(product.getName());
        }
        MenuTemplate template = menuTemplateRegistry.matchByProducts(names);
        return template == null ? null : template.getCode();
    }

    private List<Category> queryCategories(Long shopId) {
        return categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .eq(Category::getShopId, shopId)
                .eq(Category::getStatus, Category.STATUS_ENABLED)
                .orderByAsc(Category::getSort)
                .orderByAsc(Category::getId));
    }

    private List<Product> queryProducts(Long shopId) {
        return productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getShopId, shopId)
                .orderByAsc(Product::getId));
    }

    private ShopView buildView(Shop shop, String shopType, List<Category> categories, List<Product> products) {
        ShopView view = new ShopView();
        view.setId(shop.getId());
        view.setShopName(shop.getShopName());
        view.setShopType(shopType);
        view.setDescription(shop.getDescription());
        view.setAddress(shop.getAddress());
        view.setBusinessStatus(shop.getBusinessStatus());
        view.setDeliveryEnabled(shop.getDeliveryEnabled());
        view.setPickupEnabled(shop.getPickupEnabled());
        view.setDeliveryFee(shop.getDeliveryFee());
        view.setCategories(categories);
        view.setProducts(products);
        return view;
    }

    private Merchant findByUserId(Long userId) {
        List<Merchant> merchants = merchantMapper.selectList(new LambdaQueryWrapper<Merchant>()
                .eq(Merchant::getUserId, userId)
                .orderByAsc(Merchant::getId));
        return merchants.isEmpty() ? null : merchants.get(0);
    }

    private Shop findShopByUserId(Long userId) {
        Merchant merchant = findByUserId(userId);
        if (merchant == null) {
            return null;
        }
        List<Shop> shops = shopMapper.selectList(new LambdaQueryWrapper<Shop>()
                .eq(Shop::getMerchantId, merchant.getId())
                .orderByAsc(Shop::getId));
        return shops.isEmpty() ? null : shops.get(0);
    }

    private static String placeholderImage(String palette, String productName) {
        String encoded = URLEncoder.encode(productName, StandardCharsets.UTF_8).replace("+", "%20");
        return String.format(PLACEHOLDER_IMAGE, palette, encoded);
    }
}