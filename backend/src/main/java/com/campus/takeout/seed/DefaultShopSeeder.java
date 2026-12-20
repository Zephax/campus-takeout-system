package com.campus.takeout.seed;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.takeout.category.entity.Category;
import com.campus.takeout.category.mapper.CategoryMapper;
import com.campus.takeout.merchant.entity.Merchant;
import com.campus.takeout.merchant.mapper.MerchantMapper;
import com.campus.takeout.product.entity.Product;
import com.campus.takeout.product.mapper.ProductMapper;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import com.campus.takeout.user.entity.SysUser;
import com.campus.takeout.user.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 演示店铺初始化器。
 *
 * <p>应用启动后自动幂等补齐若干套默认演示店铺（商家账号 + 商家主体 + 店铺 + 分类 + 菜品），
 * 方便新拉取的项目或已有本地库直接演示多店铺浏览、下单及管理端商家管理/营业状态控制。</p>
 *
 * <p>约束：</p>
 * <ul>
 *   <li>只复用现有实体与 Mapper 读写数据，不新增表/字段、不改 mapper XML、不改任何已有模块源码；</li>
 *   <li>以「商家账号 username 已存在」判断该套数据是否已初始化，已存在则整条跳过，不覆盖用户或管理员改动的数据；</li>
 *   <li>单个店铺的初始化在一个事务内完成，失败则回滚该店并继续其他店铺，不阻断应用启动；</li>
 *   <li>可通过 campus.seed.default-shops.enabled=false 关闭（默认 true）。</li>
 * </ul>
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "campus.seed.default-shops.enabled", havingValue = "true", matchIfMissing = true)
public class DefaultShopSeeder implements ApplicationRunner {

    /** 与 docs/database.sql 演示账号 123456 相同的 BCrypt 哈希，直接复用字面量 */
    private static final String DEMO_PASSWORD_BCRYPT =
            "$2a$10$5dOEKn8KQUMTATg88K6QKeby4HAtMc0Ad9YrXtNoLNS9dr9mlLfpu";

    /** 本地美食图片路径（由前端 public 目录托管），与 docs/database.sql 演示菜品保持一致 */
    private static final String IMG_SIGNATURE_HOT_POT = "/images/products/stir-fry/signature-spicy-hot-pot.webp";
    private static final String IMG_TOMATO_HOT_POT = "/images/products/stir-fry/tomato-hot-pot.webp";
    private static final String IMG_FISH_FRAGRANT_PORK_RICE = "/images/products/staples/fish-fragrant-pork-rice.webp";
    private static final String IMG_POTATO_BEEF_RICE = "/images/products/staples/potato-beef-rice.webp";
    private static final String IMG_LUNCHEON_MEAT_SIDE = "/images/products/stir-fry/luncheon-meat-side.webp";
    private static final String IMG_LOTUS_ROOT_SIDE = "/images/products/stir-fry/lotus-root-side.webp";
    private static final String IMG_ICED_SOUR_PLUM_DRINK = "/images/products/drinks/iced-sour-plum-drink.webp";
    private static final String IMG_CHICKEN_ENERGY_SALAD = "/images/products/light-meals/chicken-energy-salad.webp";
    private static final String IMG_AVOCADO_SHRIMP_SALAD = "/images/products/light-meals/avocado-shrimp-salad.webp";
    private static final String IMG_ORANGE_JUICE = "/images/products/drinks/orange-juice.webp";
    private static final String IMG_WATERMELON_JUICE = "/images/products/drinks/watermelon-juice.webp";
    private static final String IMG_QUINOA_CHICKEN_BOWL = "/images/products/light-meals/quinoa-chicken-bowl.webp";
    private static final String IMG_WHOLE_WHEAT_HAM_SANDWICH = "/images/products/light-meals/whole-wheat-ham-sandwich.webp";
    private static final String IMG_ICED_AMERICANO = "/images/products/drinks/iced-americano.webp";
    private static final String IMG_BEEF_NOODLES = "/images/products/noodles/beef-noodles.webp";
    private static final String IMG_HEARTY_BRAISED_NOODLES = "/images/products/noodles/hearty-braised-noodles.webp";
    private static final String IMG_TOMATO_EGG_NOODLE_RICE = "/images/products/noodles/tomato-egg-noodle-rice.webp";
    private static final String IMG_ONION_PORK_STIR_FRIED_NOODLES = "/images/products/noodles/onion-pork-stir-fried-noodles.webp";
    private static final String IMG_CHONGQING_NOODLES = "/images/products/noodles/chongqing-noodles.webp";
    private static final String IMG_OIL_SPLASHED_NOODLES = "/images/products/noodles/oil-splashed-noodles.webp";
    private static final String IMG_HOT_SOUR_GLASS_NOODLES = "/images/products/noodles/hot-sour-glass-noodles.webp";
    private static final String IMG_ROUJIAMO = "/images/products/snacks/roujiamo.webp";

    private final UserMapper userMapper;
    private final MerchantMapper merchantMapper;
    private final ShopMapper shopMapper;
    private final CategoryMapper categoryMapper;
    private final ProductMapper productMapper;
    private final TransactionTemplate transactionTemplate;

    public DefaultShopSeeder(UserMapper userMapper, MerchantMapper merchantMapper, ShopMapper shopMapper,
                             CategoryMapper categoryMapper, ProductMapper productMapper,
                             PlatformTransactionManager transactionManager) {
        this.userMapper = userMapper;
        this.merchantMapper = merchantMapper;
        this.shopMapper = shopMapper;
        this.categoryMapper = categoryMapper;
        this.productMapper = productMapper;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
    }

    @Override
    public void run(ApplicationArguments args) {
        List<String> initialized = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (ShopSeed seed : DEFAULT_SHOPS) {
            try {
                Boolean done = transactionTemplate.execute(status -> seedOneShop(seed));
                if (Boolean.TRUE.equals(done)) {
                    initialized.add(seed.username());
                } else {
                    skipped.add(seed.username());
                }
            } catch (Exception ex) {
                // 单个店铺初始化失败仅回滚该店数据并继续，不让任何种子数据阻断应用启动
                log.warn("演示店铺 [{}]({}) 初始化失败，该店数据已回滚并跳过", seed.shopName(), seed.username(), ex);
                skipped.add(seed.username());
            }
        }
        log.info("演示店铺初始化完成：新增 {}，跳过 {}（已存在或失败，均不产生重复数据）", initialized, skipped);
    }

    /**
     * 单套店铺的完整初始化，调用方需保证处于事务中。
     *
     * @return true 表示本次写入；false 表示账号已存在，整条跳过不写入
     */
    private boolean seedOneShop(ShopSeed seed) {
        Long exists = userMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, seed.username()));
        if (exists != null && exists > 0) {
            return false;
        }

        SysUser user = new SysUser();
        user.setUsername(seed.username());
        user.setPassword(DEMO_PASSWORD_BCRYPT);
        user.setNickname(seed.nickname());
        user.setPhone(seed.phone());
        user.setRole(SysUser.ROLE_MERCHANT);
        user.setStatus(SysUser.STATUS_ENABLED);
        userMapper.insert(user);

        Merchant merchant = new Merchant();
        merchant.setUserId(user.getId());
        merchant.setMerchantName(seed.merchantName());
        merchant.setContactPhone(seed.phone());
        merchant.setAuditStatus(Merchant.AUDIT_APPROVED);
        // reject_reason 保持 null，不写入
        merchantMapper.insert(merchant);

        Shop shop = new Shop();
        shop.setMerchantId(merchant.getId());
        shop.setShopName(seed.shopName());
        shop.setDescription(seed.description());
        shop.setAddress(seed.address());
        shop.setBusinessStatus(seed.businessStatus());
        shop.setDeliveryEnabled(true);
        shop.setPickupEnabled(true);
        shop.setDeliveryFee(new BigDecimal(seed.deliveryFee()));
        shopMapper.insert(shop);

        int sort = 0;
        for (CategorySeed categorySeed : seed.categories()) {
            Category category = new Category();
            category.setShopId(shop.getId());
            category.setName(categorySeed.name());
            category.setSort(++sort);
            category.setStatus(Category.STATUS_ENABLED);
            categoryMapper.insert(category);
            for (ProductSeed productSeed : categorySeed.products()) {
                productMapper.insert(productSeed.toEntity(shop.getId(), category.getId()));
            }
        }
        return true;
    }

    /** 菜品种子数据 */
    private record ProductSeed(String name, String description, String image, String price, int spicyLevel) {

        Product toEntity(Long shopId, Long categoryId) {
            Product product = new Product();
            product.setShopId(shopId);
            product.setCategoryId(categoryId);
            product.setName(name);
            product.setDescription(description);
            product.setImage(image);
            product.setPrice(new BigDecimal(price));
            product.setStock(100);
            product.setSales(0);
            product.setStatus(Product.STATUS_ON_SHELF);
            product.setSpicyLevel(spicyLevel);
            return product;
        }
    }

    /** 分类种子数据 */
    private record CategorySeed(String name, List<ProductSeed> products) {
    }

    /** 整套店铺种子数据 */
    private record ShopSeed(String username, String nickname, String phone, String merchantName,
                            String shopName, String description, String address, String businessStatus,
                            String deliveryFee, List<CategorySeed> categories) {
    }

    private static ProductSeed p(String name, String description, String image, String price) {
        return new ProductSeed(name, description, image, price, 0);
    }

    private static ProductSeed p(String name, String description, String image, String price,
                                 int spicyLevel) {
        return new ProductSeed(name, description, image, price, spicyLevel);
    }

    private static CategorySeed c(String name, ProductSeed... products) {
        return new CategorySeed(name, List.of(products));
    }

    private static final List<ShopSeed> DEFAULT_SHOPS = List.of(
            new ShopSeed("merchant2", "陈香锅", "13800000012", "川香麻辣香锅",
                    "川香麻辣香锅", "现炒现拌麻辣香锅，盖浇饭量大实惠", "二食堂 1 楼 105",
                    Shop.STATUS_OPEN, "3.00",
                    List.of(
                            c("招牌香锅",
                                    p("招牌麻辣香锅", "现炒现拌，荤素搭配，麻辣鲜香", IMG_SIGNATURE_HOT_POT, "18.00", 3),
                                    p("番茄香锅", "番茄酸甜汤底，不吃辣也过瘾", IMG_TOMATO_HOT_POT, "19.00")),
                            c("盖浇饭",
                                    p("鱼香肉丝盖浇饭", "酸辣开胃，肉丝滑嫩", IMG_FISH_FRAGRANT_PORK_RICE, "14.00", 1),
                                    p("土豆牛肉盖浇饭", "大块牛肉配软糯土豆，饱腹首选", IMG_POTATO_BEEF_RICE, "15.00")),
                            c("香锅配菜",
                                    p("午餐肉配菜", "酥香午餐肉，香锅好搭档", IMG_LUNCHEON_MEAT_SIDE, "8.00"),
                                    p("藕片配菜", "脆爽藕片，入味下饭", IMG_LOTUS_ROOT_SIDE, "6.00")),
                            c("饮品小吃",
                                    p("冰镇酸梅汤", "酸甜冰爽，解辣神器", IMG_ICED_SOUR_PLUM_DRINK, "5.00")))),

            new ShopSeed("merchant3", "宋轻食", "13800000023", "青禾轻食",
                    "青禾轻食·鲜果饮", "低脂轻食与鲜榨果汁，健康减脂好搭档", "三食堂 2 楼 208",
                    Shop.STATUS_CLOSED, "4.00",
                    List.of(
                            c("低脂沙拉",
                                    p("鸡胸肉能量沙拉", "低脂鸡胸配新鲜蔬菜，轻盈一餐", IMG_CHICKEN_ENERGY_SALAD, "16.00"),
                                    p("牛油果虾仁沙拉", "牛油果绵密，虾仁Q弹", IMG_AVOCADO_SHRIMP_SALAD, "22.00")),
                            c("鲜榨果汁",
                                    p("鲜榨橙汁", "现榨橙汁，维C满满", IMG_ORANGE_JUICE, "10.00"),
                                    p("当季西瓜汁", "清甜多汁，解暑必备", IMG_WATERMELON_JUICE, "8.00")),
                            c("谷物轻食",
                                    p("藜麦鸡胸碗", "藜麦+鸡胸+时蔬，营养均衡", IMG_QUINOA_CHICKEN_BOWL, "18.00"),
                                    p("全麦火腿三明治", "全麦面包，低负担轻食", IMG_WHOLE_WHEAT_HAM_SANDWICH, "12.00")),
                            c("咖啡茶饮",
                                    p("冰美式", "现磨咖啡豆，冰爽提神", IMG_ICED_AMERICANO, "9.00")))),

            new ShopSeed("merchant4", "郑师傅", "13800000034", "老陕面馆",
                    "老陕面馆·手工面", "手工拉面现拉现煮，面食小吃地道实惠", "商业街 12 号",
                    Shop.STATUS_OPEN, "2.00",
                    List.of(
                            c("手工面",
                                    p("牛肉手工拉面", "大块牛肉，手工拉面筋道爽滑", IMG_BEEF_NOODLES, "16.00"),
                                    p("油泼扯面", "油泼辣子香而不燥，面宽有嚼劲", IMG_OIL_SPLASHED_NOODLES, "12.00", 1),
                                    p("滋补烩面", "浓汤烩面，配料丰富", IMG_HEARTY_BRAISED_NOODLES, "13.00")),
                            c("盖浇面",
                                    p("番茄鸡蛋盖浇面", "家常经典，酸甜开胃", IMG_TOMATO_EGG_NOODLE_RICE, "10.00"),
                                    p("洋葱肉丝炒面", "锅气十足，酱香浓郁", IMG_ONION_PORK_STIR_FRIED_NOODLES, "13.00")),
                            c("陕味小面",
                                    p("重庆小面", "麻辣鲜香，地道小面", IMG_CHONGQING_NOODLES, "11.00", 2),
                                    p("酸辣粉", "酸辣爽滑，红薯粉Q弹", IMG_HOT_SOUR_GLASS_NOODLES, "10.00", 2)),
                            c("特色小吃",
                                    p("腊汁肉夹馍", "馍酥肉香，满口留香", IMG_ROUJIAMO, "8.00")))));
}