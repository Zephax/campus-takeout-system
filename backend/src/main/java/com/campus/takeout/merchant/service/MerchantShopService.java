package com.campus.takeout.merchant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.takeout.category.entity.Category;
import com.campus.takeout.category.mapper.CategoryMapper;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.merchant.dto.CreateShopRequest;
import com.campus.takeout.merchant.dto.MerchantOnboardingView;
import com.campus.takeout.merchant.dto.MerchantReapplyRequest;
import com.campus.takeout.merchant.dto.ShopTypeOption;
import com.campus.takeout.merchant.dto.ShopView;
import com.campus.takeout.merchant.entity.Merchant;
import com.campus.takeout.merchant.mapper.MerchantMapper;
import com.campus.takeout.merchant.menu.MenuTemplate;
import com.campus.takeout.merchant.menu.MenuTemplateRegistry;
import com.campus.takeout.product.entity.Product;
import com.campus.takeout.product.mapper.ProductMapper;
import com.campus.takeout.product.service.ProductImageCatalog;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import com.campus.takeout.shop.service.ShopAccessService;
import com.campus.takeout.user.entity.SysUser;
import com.campus.takeout.user.mapper.UserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 商家端店铺业务：入驻状态、重新申请、创建店铺（按店铺类型初始化差异化菜单）、
 * 查询自己的店铺、开关自己的店铺。
 */
@Service
public class MerchantShopService {

    /** 配送费默认值：请求未传时为 3 元 */
    private static final BigDecimal DEFAULT_DELIVERY_FEE = new BigDecimal("3.00");

    /** 新建菜品默认库存 */
    private static final int DEFAULT_STOCK = 100;

    private final MerchantMapper merchantMapper;
    private final ShopMapper shopMapper;
    private final CategoryMapper categoryMapper;
    private final ProductMapper productMapper;
    private final MenuTemplateRegistry menuTemplateRegistry;
    private final UserMapper userMapper;
    private final ShopAccessService shopAccessService;

    public MerchantShopService(MerchantMapper merchantMapper, ShopMapper shopMapper, CategoryMapper categoryMapper,
                               ProductMapper productMapper, MenuTemplateRegistry menuTemplateRegistry,
                               UserMapper userMapper, ShopAccessService shopAccessService) {
        this.merchantMapper = merchantMapper;
        this.shopMapper = shopMapper;
        this.categoryMapper = categoryMapper;
        this.productMapper = productMapper;
        this.menuTemplateRegistry = menuTemplateRegistry;
        this.userMapper = userMapper;
        this.shopAccessService = shopAccessService;
    }

    /**
     * 商家入驻状态机：停用账号 / 待审核 / 已驳回 / 已通过但未开店 / 已通过且有店铺。
     * 不自动创建任何默认店铺。
     */
    public MerchantOnboardingView getOnboarding(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "用户不存在或已被删除");
        }
        boolean enabled = user.getStatus() != null && user.getStatus() == SysUser.STATUS_ENABLED;
        Merchant merchant = shopAccessService.findMerchantByUserId(userId);
        Shop shop = merchant == null ? null : findShopByMerchantId(merchant.getId());

        MerchantOnboardingView view = new MerchantOnboardingView();
        view.setUserId(user.getId());
        view.setUsername(user.getUsername());
        view.setAccountEnabled(enabled);
        if (merchant != null) {
            view.setMerchantId(merchant.getId());
            view.setMerchantName(merchant.getMerchantName());
            view.setContactPhone(merchant.getContactPhone());
            view.setAuditStatus(merchant.getAuditStatus());
            view.setRejectReason(merchant.getRejectReason());
        }
        if (shop != null) {
            view.setShopId(shop.getId());
            view.setShopName(shop.getShopName());
            view.setBusinessStatus(shop.getBusinessStatus());
            view.setAdminControlStatus(shop.getAdminControlStatus());
            view.setAdminControlReason(shop.getAdminControlReason());
        }

        if (!enabled) {
            view.setState(MerchantOnboardingView.STATE_DISABLED);
        } else if (merchant == null || Merchant.AUDIT_PENDING.equals(merchant.getAuditStatus())) {
            view.setState(MerchantOnboardingView.STATE_PENDING_AUDIT);
        } else if (Merchant.AUDIT_REJECTED.equals(merchant.getAuditStatus())) {
            view.setState(MerchantOnboardingView.STATE_REJECTED);
        } else if (shop == null) {
            view.setState(MerchantOnboardingView.STATE_NO_SHOP);
        } else {
            view.setState(MerchantOnboardingView.STATE_SHOP_READY);
        }
        return view;
    }

    /**
     * 入驻被驳回后重新提交：仅 REJECTED 状态可操作，清空驳回原因并回到 PENDING。
     */
    @Transactional
    public MerchantOnboardingView reapply(Long userId, MerchantReapplyRequest request) {
        SysUser user = shopAccessService.requireEnabledAccount(userId);
        Merchant merchant = shopAccessService.findMerchantByUserId(userId);
        if (merchant == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "未找到商家入驻申请，请重新注册");
        }
        if (!Merchant.AUDIT_REJECTED.equals(merchant.getAuditStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "当前审核状态不允许重新提交申请");
        }

        String merchantName = merchant.getMerchantName();
        String contactPhone = merchant.getContactPhone();
        if (request != null && request.getMerchantName() != null) {
            if (!StringUtils.hasText(request.getMerchantName())) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "商家名称不能为空");
            }
            merchantName = request.getMerchantName().trim();
        }
        if (request != null && request.getContactPhone() != null) {
            if (!StringUtils.hasText(request.getContactPhone())) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "联系电话不能为空");
            }
            contactPhone = request.getContactPhone().trim();
        }

        int rows = merchantMapper.update(null, new LambdaUpdateWrapper<Merchant>()
                .eq(Merchant::getId, merchant.getId())
                .eq(Merchant::getAuditStatus, Merchant.AUDIT_REJECTED)
                .set(Merchant::getAuditStatus, Merchant.AUDIT_PENDING)
                .set(Merchant::getRejectReason, null)
                .set(Merchant::getMerchantName, merchantName)
                .set(Merchant::getContactPhone, contactPhone));
        if (rows == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "审核状态已变更，请刷新后重试");
        }
        return getOnboarding(user.getId());
    }

    /**
     * 创建店铺：用 JWT userId 定位商家，校验账号启用、审核状态与「一家店」约束后，
     * 在事务内插入店铺（初始 CLOSED，由商家后续自行开店）并按模板初始化分类与菜品。
     * 任意一步失败整体回滚，不会留下残缺数据。
     */
    @Transactional
    public ShopView create(Long userId, CreateShopRequest request) {
        SysUser user = shopAccessService.requireEnabledAccount(userId);
        Merchant merchant = shopAccessService.findMerchantByUserId(userId);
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
        boolean deliveryEnabled = !Boolean.FALSE.equals(request.getDeliveryEnabled());
        boolean pickupEnabled = !Boolean.FALSE.equals(request.getPickupEnabled());
        if (!deliveryEnabled && !pickupEnabled) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "商家配送与到店自取至少开启一项");
        }
        MenuTemplate template = menuTemplateRegistry.resolve(request.getShopType());
        if (template == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "店铺类型不存在");
        }

        Shop shop = new Shop();
        shop.setMerchantId(merchant.getId());
        shop.setShopName(request.getShopName().trim());
        shop.setDescription(StringUtils.hasText(request.getDescription()) ? request.getDescription().trim() : null);
        shop.setLogo(StringUtils.hasText(request.getLogo()) ? request.getLogo().trim() : null);
        shop.setAddress(request.getAddress().trim());
        shop.setBusinessStatus(Shop.STATUS_CLOSED);
        shop.setAdminControlStatus(Shop.ADMIN_CONTROL_NORMAL);
        shop.setAdminControlReason(null);
        shop.setDeliveryEnabled(deliveryEnabled);
        shop.setPickupEnabled(pickupEnabled);
        shop.setDeliveryFee(request.getDeliveryFee() == null ? DEFAULT_DELIVERY_FEE : request.getDeliveryFee());
        try {
            shopMapper.insert(shop);
        } catch (DuplicateKeyException e) {
            // 唯一索引 uk_shop_merchant 兜底并发重复创建
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "已创建过店铺，请勿重复提交");
        }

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
                product.setImage(ProductImageCatalog.imageOf(productSeed.name()));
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
        SysUser user = shopAccessService.requireEnabledAccount(userId);
        if (user == null) {
            return null;
        }
        Merchant merchant = shopAccessService.findMerchantByUserId(userId);
        if (merchant == null) {
            return null;
        }
        if (!Merchant.AUDIT_APPROVED.equals(merchant.getAuditStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "商家尚未通过审核，暂不能访问店铺");
        }
        Shop shop = findShopByMerchantId(merchant.getId());
        if (shop == null) {
            return null;
        }
        List<Category> categories = queryCategories(shop.getId());
        List<Product> products = queryProducts(shop.getId());
        return buildView(shop, inferShopType(products), categories, products);
    }

    /**
     * 商家开关自己的店铺；只允许操作 merchant_id 归属当前商家的店铺。
     * 被管理员强制关闭时禁止开店；目标值与当前值相同则幂等返回。
     */
    @Transactional
    public ShopView updateStatus(Long userId, String businessStatus) {
        if (!Shop.STATUS_OPEN.equals(businessStatus) && !Shop.STATUS_CLOSED.equals(businessStatus)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "营业状态不合法");
        }
        shopAccessService.requireApprovedMerchant(userId);
        Merchant merchant = shopAccessService.findMerchantByUserId(userId);
        Shop shop = findShopByMerchantId(merchant.getId());
        if (shop == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "尚未创建店铺");
        }
        boolean forceClosed = Shop.ADMIN_CONTROL_FORCE_CLOSED.equals(shop.getAdminControlStatus());
        if (Shop.STATUS_OPEN.equals(businessStatus) && forceClosed) {
            String reason = shop.getAdminControlReason();
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    StringUtils.hasText(reason)
                            ? "店铺已被管理员强制关闭，无法开店：" + reason
                            : "店铺已被管理员强制关闭，无法开店");
        }
        if (businessStatus.equals(shop.getBusinessStatus())) {
            return getMyShop(userId);
        }
        LambdaUpdateWrapper<Shop> update = new LambdaUpdateWrapper<Shop>()
                .eq(Shop::getId, shop.getId())
                .eq(Shop::getBusinessStatus, shop.getBusinessStatus())
                .set(Shop::getBusinessStatus, businessStatus);
        if (Shop.STATUS_OPEN.equals(businessStatus)) {
            // 商家端开店必须同时满足未被管理员强制关闭，防止并发下绕过管控
            update.and(w -> w.isNull(Shop::getAdminControlStatus)
                    .or().eq(Shop::getAdminControlStatus, Shop.ADMIN_CONTROL_NORMAL));
        }
        int rows = shopMapper.update(null, update);
        if (rows == 0) {
            Shop latest = shopMapper.selectById(shop.getId());
            if (Shop.STATUS_OPEN.equals(businessStatus)
                    && latest != null && Shop.ADMIN_CONTROL_FORCE_CLOSED.equals(latest.getAdminControlStatus())) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "店铺已被管理员强制关闭，无法开店");
            }
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "店铺营业状态已变更，请刷新后重试");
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
        view.setLogo(shop.getLogo());
        view.setAddress(shop.getAddress());
        view.setBusinessStatus(shop.getBusinessStatus());
        view.setAdminControlStatus(shop.getAdminControlStatus());
        view.setAdminControlReason(shop.getAdminControlReason());
        view.setDeliveryEnabled(shop.getDeliveryEnabled());
        view.setPickupEnabled(shop.getPickupEnabled());
        view.setDeliveryFee(shop.getDeliveryFee());
        view.setCategories(categories);
        view.setProducts(products);
        return view;
    }

    private Shop findShopByMerchantId(Long merchantId) {
        List<Shop> shops = shopMapper.selectList(new LambdaQueryWrapper<Shop>()
                .eq(Shop::getMerchantId, merchantId)
                .orderByAsc(Shop::getId));
        return shops.isEmpty() ? null : shops.get(0);
    }
}
