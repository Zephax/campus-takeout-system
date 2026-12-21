package com.campus.takeout.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.takeout.cart.entity.Cart;
import com.campus.takeout.cart.entity.CartItem;
import com.campus.takeout.cart.mapper.CartItemMapper;
import com.campus.takeout.cart.mapper.CartMapper;
import com.campus.takeout.category.entity.Category;
import com.campus.takeout.category.mapper.CategoryMapper;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.campus.takeout.order.dto.CreateOrderRequest;
import com.campus.takeout.order.dto.OrderDetail;
import com.campus.takeout.order.dto.ReviewRequest;
import com.campus.takeout.order.entity.OrderItem;
import com.campus.takeout.order.entity.Orders;
import com.campus.takeout.order.entity.Review;
import com.campus.takeout.order.enums.OrderStatus;
import com.campus.takeout.order.mapper.OrderItemMapper;
import com.campus.takeout.order.mapper.OrdersMapper;
import com.campus.takeout.order.mapper.ReviewMapper;
import com.campus.takeout.notification.entity.Notification;
import com.campus.takeout.notification.service.NotificationService;
import com.campus.takeout.payment.service.PaymentService;
import com.campus.takeout.product.entity.Product;
import com.campus.takeout.product.mapper.ProductMapper;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import com.campus.takeout.shop.service.ShopAccessService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 订单业务：下单、列表、详情、取消、支付。
 * <p>
 * 金额只信后端：明细来自购物车，单价/库存/店铺状态实时查库，请求体不包含任何金额字段。
 * 订单归属一律按 JWT 中的 userId 校验，商家/管理员视角的接口由 merchant 模块另行实现。
 */
@Service
public class OrderService {

    private static final BigDecimal ZERO_AMOUNT = new BigDecimal("0.00");

    /**
     * 菜品分类 -> 订单号字母前缀（与 docs/database.sql 的 category 种子对齐）：
     * 主食A 小炒B 饮品C 汤粥D 沙拉轻食E 小吃炸物F。
     */
    private static final Map<String, String> CATEGORY_LETTER = Map.of(
            "主食", "A", "小炒", "B", "饮品", "C", "汤粥", "D", "沙拉轻食", "E", "小吃炸物", "F");

    private final OrdersMapper ordersMapper;
    private final OrderItemMapper orderItemMapper;
    private final CartMapper cartMapper;
    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;
    private final ShopMapper shopMapper;
    private final PaymentService paymentService;
    private final ReviewMapper reviewMapper;
    private final ShopAccessService shopAccessService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public OrderService(OrdersMapper ordersMapper, OrderItemMapper orderItemMapper,
                        CartMapper cartMapper, CartItemMapper cartItemMapper,
                        ProductMapper productMapper, CategoryMapper categoryMapper,
                        ShopMapper shopMapper, PaymentService paymentService,
                        ReviewMapper reviewMapper, ShopAccessService shopAccessService,
                        NotificationService notificationService,
                        ObjectMapper objectMapper) {
        this.ordersMapper = ordersMapper;
        this.orderItemMapper = orderItemMapper;
        this.cartMapper = cartMapper;
        this.cartItemMapper = cartItemMapper;
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.shopMapper = shopMapper;
        this.paymentService = paymentService;
        this.reviewMapper = reviewMapper;
        this.shopAccessService = shopAccessService;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    /**
     * 创建订单（单事务）：重新校验店铺营业、菜品上架、库存，按数据库价格计算金额，
     * 写订单 + 明细快照 + 原子扣库存 + 清空购物车；任意一步失败整单回滚。
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderDetail create(Long userId, CreateOrderRequest request) {
        Shop shop = shopMapper.selectById(request.getShopId());
        if (shop == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        // 下单时重新校验：营业中、未被管理员强制关闭、商家审核通过且账号启用
        shopAccessService.requireOrderable(shop);

        Cart cart = cartMapper.selectOne(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getUserId, userId)
                .eq(Cart::getShopId, shop.getId()));
        if (cart == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "购物车为空，请先添加菜品");
        }
        List<CartItem> cartItems = cartItemMapper.selectList(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getCartId, cart.getId())
                .orderByAsc(CartItem::getId));
        if (cartItems.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "购物车为空，请先添加菜品");
        }

        boolean pickup = Orders.DELIVERY_TYPE_PICKUP.equals(request.getDeliveryType());
        if (pickup && !Boolean.TRUE.equals(shop.getPickupEnabled())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该店铺不支持到店自取");
        }
        if (!pickup && !Boolean.TRUE.equals(shop.getDeliveryEnabled())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该店铺不支持商家配送");
        }
        String address = StringUtils.hasText(request.getAddress()) ? request.getAddress().trim() : null;
        if (!pickup && address == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "配送地址不能为空");
        }
        if (pickup) {
            address = null;
        }

        Map<Long, Product> productMap = loadProducts(cartItems);
        Category firstCategory = resolveFirstCategory(cartItems, productMap);
        List<OrderItem> orderItems = new ArrayList<>(cartItems.size());
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (CartItem cartItem : cartItems) {
            Product product = productMap.get(cartItem.getProductId());
            if (product == null) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "购物车中有菜品已不存在，请刷新购物车");
            }
            checkProduct(shop, product, cartItem.getQuantity());

            BigDecimal subtotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(cartItem.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);

            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(product.getId());
            orderItem.setProductName(product.getName());
            orderItem.setProductImage(product.getImage());
            orderItem.setPrice(product.getPrice());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setSubtotal(subtotal);
            orderItems.add(orderItem);

            totalAmount = totalAmount.add(subtotal);
        }
        totalAmount = totalAmount.setScale(2, RoundingMode.HALF_UP);

        BigDecimal deliveryFee = pickup ? ZERO_AMOUNT
                : (shop.getDeliveryFee() == null
                        ? ZERO_AMOUNT
                        : shop.getDeliveryFee().setScale(2, RoundingMode.HALF_UP));
        BigDecimal payAmount = totalAmount.add(deliveryFee).setScale(2, RoundingMode.HALF_UP);

        Orders order = new Orders();
        order.setOrderNo(generateOrderNo(firstCategory));
        order.setOrderDate(LocalDate.now());
        order.setUserId(userId);
        order.setShopId(shop.getId());
        order.setTotalAmount(totalAmount);
        order.setDeliveryFee(deliveryFee);
        order.setPayAmount(payAmount);
        order.setDeliveryType(request.getDeliveryType());
        order.setAddress(address);
        order.setRemark(StringUtils.hasText(request.getRemark()) ? request.getRemark().trim() : null);
        order.setOrderStatus(OrderStatus.PENDING_PAYMENT);
        order.setPayStatus(Orders.PAY_STATUS_UNPAID);
        ordersMapper.insert(order);

        for (OrderItem orderItem : orderItems) {
            orderItem.setOrderId(order.getId());
            // 条件扣库存是并发下的最终防线：影响 0 行说明已被其他订单抢占，抛异常触发整单回滚
            if (productMapper.deductStock(orderItem.getProductId(), orderItem.getQuantity()) != 1) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                        orderItem.getProductName() + " 库存不足，请刷新后重试");
            }
            orderItemMapper.insert(orderItem);
        }

        // 下单成功后清空该店铺购物车，下次添加会重新创建
        cartItemMapper.delete(new LambdaQueryWrapper<CartItem>().eq(CartItem::getCartId, cart.getId()));
        cartMapper.deleteById(cart.getId());

        // 重新查询以拿到数据库默认值（createTime 等）
        return detailOf(ordersMapper.selectById(order.getId()));
    }

    /** 当前用户订单列表，新的在前，明细按订单批量查询避免 N+1 */
    public List<OrderDetail> list(Long userId) {
        List<Orders> orders = ordersMapper.selectList(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getUserId, userId)
                .orderByDesc(Orders::getCreateTime)
                .orderByDesc(Orders::getId));
        if (orders.isEmpty()) {
            return List.of();
        }

        List<Long> orderIds = orders.stream().map(Orders::getId).toList();
        List<OrderItem> allItems = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .in(OrderItem::getOrderId, orderIds)
                .orderByAsc(OrderItem::getId));
        Map<Long, List<OrderItem>> itemsByOrder = new HashMap<>();
        for (OrderItem item : allItems) {
            itemsByOrder.computeIfAbsent(item.getOrderId(), key -> new ArrayList<>()).add(item);
        }

        Map<Long, String> shopNames = new HashMap<>();
        List<Long> shopIds = orders.stream().map(Orders::getShopId).distinct().toList();
        for (Shop shop : shopMapper.selectBatchIds(shopIds)) {
            shopNames.put(shop.getId(), shop.getShopName());
        }

        List<Review> reviews = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .in(Review::getOrderId, orderIds)
                .select(Review::getOrderId));
        Set<Long> reviewedOrderIds = reviews.stream().map(Review::getOrderId).collect(Collectors.toSet());

        List<OrderDetail> details = new ArrayList<>(orders.size());
        for (Orders order : orders) {
            OrderDetail detail = OrderDetail.from(order, shopNames.get(order.getShopId()),
                    itemsByOrder.getOrDefault(order.getId(), List.of()));
            detail.setReviewed(reviewedOrderIds.contains(order.getId()));
            details.add(detail);
        }
        return details;
    }

    /** 订单详情：只能看自己的订单 */
    public OrderDetail detail(Long userId, Long orderId) {
        return detailOf(requireOwnedOrder(userId, orderId));
    }

    /**
     * 取消待支付订单：条件更新防并发重复取消，成功后回补库存与销量。
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderDetail cancel(Long userId, Long orderId) {
        Orders order = requireOwnedOrder(userId, orderId);
        if (order.getOrderStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "仅待支付订单可以取消");
        }

        int rows = ordersMapper.update(null, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, orderId)
                .eq(Orders::getUserId, userId)
                .eq(Orders::getOrderStatus, OrderStatus.PENDING_PAYMENT)
                .set(Orders::getOrderStatus, OrderStatus.CANCELLED));
        if (rows != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "订单状态已变更，请刷新后重试");
        }

        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId));
        for (OrderItem item : items) {
            productMapper.restoreStock(item.getProductId(), item.getQuantity());
        }

        return detailOf(ordersMapper.selectById(orderId));
    }

    /**
     * 模拟支付：校验归属与状态，实际状态迁移与流水写入由 PaymentService 在事务内完成，
     * 条件更新保证重复支付只有第一次成功。
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderDetail pay(Long userId, Long orderId) {
        Orders order = requireOwnedOrder(userId, orderId);
        if (Orders.PAY_STATUS_PAID.equals(order.getPayStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "订单已支付，请勿重复支付");
        }
        if (order.getOrderStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "当前订单状态不可支付");
        }

        paymentService.mockPay(order);
        notificationService.notifyMerchantOfShop(order.getShopId(),
                Notification.TYPE_NEW_ORDER, "新订单待接单",
                "订单 " + order.getOrderNo() + " 已支付，请及时接单",
                Notification.REF_ORDER, order.getId());
        return detailOf(ordersMapper.selectById(orderId));
    }

    /**
     * 确认订单完成：仅已完成订单可确认，幂等（重复确认直接返回最新详情）。
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderDetail confirm(Long userId, Long orderId) {
        Orders order = requireOwnedOrder(userId, orderId);
        if (order.getOrderStatus() != OrderStatus.COMPLETED) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "仅已完成的订单可以确认完成");
        }
        if (order.getConfirmTime() == null) {
            ordersMapper.update(null, new LambdaUpdateWrapper<Orders>()
                    .eq(Orders::getId, orderId)
                    .eq(Orders::getUserId, userId)
                    .eq(Orders::getOrderStatus, OrderStatus.COMPLETED)
                    .isNull(Orders::getConfirmTime)
                    .set(Orders::getConfirmTime, LocalDateTime.now()));
        }
        return detailOf(ordersMapper.selectById(orderId));
    }

    /**
     * 提交评价：每单一次，按订单内菜品逐项打分写入 review 表（product_id 非空，供 AI 推荐聚合评分），
     * 整单文字评价写入每条菜品记录。校验归属、订单已完成、未评价过。
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderDetail review(Long userId, Long orderId, ReviewRequest request) {
        Orders order = requireOwnedOrder(userId, orderId);
        if (order.getOrderStatus() != OrderStatus.COMPLETED) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "仅已完成的订单可以评价");
        }
        long existed = reviewMapper.selectCount(new LambdaQueryWrapper<Review>()
                .eq(Review::getOrderId, orderId));
        if (existed > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该订单已评价，不能重复评价");
        }

        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId));
        Set<Long> productIds = items.stream().map(OrderItem::getProductId).collect(Collectors.toSet());
        Map<Long, Integer> ratings = new LinkedHashMap<>();
        for (ReviewRequest.ItemRating item : request.getItems()) {
            if (item.getProductId() == null || !productIds.contains(item.getProductId())) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "评价的菜品不属于该订单");
            }
            if (item.getRating() == null || item.getRating() < 1 || item.getRating() > 5) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "评分需在 1-5 之间");
            }
            // 同一菜品重复提交时以最后一次为准
            ratings.put(item.getProductId(), item.getRating());
        }
        if (ratings.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请至少对一个菜品评分");
        }

        String content = StringUtils.hasText(request.getContent()) ? request.getContent().trim() : null;
        String imagesJson = serializeImages(request.getImages());
        for (Map.Entry<Long, Integer> entry : ratings.entrySet()) {
            Review review = new Review();
            review.setOrderId(orderId);
            review.setUserId(userId);
            review.setProductId(entry.getKey());
            review.setShopId(order.getShopId());
            review.setRating(entry.getValue());
            review.setContent(content);
            review.setImages(imagesJson);
            reviewMapper.insert(review);
        }
        notificationService.notifyMerchantOfShop(order.getShopId(),
                Notification.TYPE_NEW_REVIEW, "收到新评价",
                "订单 " + order.getOrderNo() + " 收到学生评价，请及时查看回复",
                Notification.REF_REVIEW, orderId);
        return detailOf(ordersMapper.selectById(orderId));
    }

    /** 校验并序列化评价图片：最多 6 张，仅接受 dataURL，返回 JSON 数组字符串（无图返回 null）。 */
    private String serializeImages(List<String> images) {
        if (images == null || images.isEmpty()) {
            return null;
        }
        List<String> cleaned = new ArrayList<>(images.size());
        for (String image : images) {
            if (!StringUtils.hasText(image)) {
                continue;
            }
            String value = image.trim();
            if (!value.startsWith("data:image/")) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "评价图片格式不正确");
            }
            if (value.length() > 2_000_000) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "评价图片过大，请压缩后再上传");
            }
            cleaned.add(value);
        }
        if (cleaned.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(cleaned);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "评价图片处理失败");
        }
    }

    private Orders requireOwnedOrder(Long userId, Long orderId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if (!order.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权操作该订单");
        }
        return order;
    }

    private OrderDetail detailOf(Orders order) {
        Shop shop = shopMapper.selectById(order.getShopId());
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, order.getId())
                .orderByAsc(OrderItem::getId));
        OrderDetail detail = OrderDetail.from(order, shop == null ? null : shop.getShopName(), items);
        detail.setReviewed(reviewMapper.selectCount(new LambdaQueryWrapper<Review>()
                .eq(Review::getOrderId, order.getId())) > 0);
        return detail;
    }

    private Map<Long, Product> loadProducts(List<CartItem> cartItems) {
        List<Long> productIds = cartItems.stream().map(CartItem::getProductId).distinct().toList();
        Map<Long, Product> productMap = new HashMap<>();
        for (Product product : productMapper.selectBatchIds(productIds)) {
            productMap.put(product.getId(), product);
        }
        return productMap;
    }

    private void checkProduct(Shop shop, Product product, int quantity) {
        if (!shop.getId().equals(product.getShopId())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "购物车中存在其他店铺的菜品");
        }
        if (!Integer.valueOf(Product.STATUS_ON_SHELF).equals(product.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), product.getName() + " 已下架");
        }
        if (product.getStock() == null || product.getStock() < quantity) {
            int stock = product.getStock() == null ? 0 : product.getStock();
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    product.getName() + " 库存不足，当前仅剩 " + stock + " 份");
        }
    }

    /**
     * 生成订单号：首个菜品分类字母 + 当日该分类序号（按天清零）。
     * 序号 = 当日该前缀订单数 + 1，唯一键 (order_date, order_no) 兜底并发冲突。
     */
    private String generateOrderNo(Category category) {
        String letter = letterOf(category);
        LocalDate today = LocalDate.now();
        long count = ordersMapper.selectCount(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getOrderDate, today)
                .likeRight(Orders::getOrderNo, letter));
        return letter + (count + 1);
    }

    /**
     * 首个菜品：购物车明细已按 id 升序，取第一项对应商品的分类。
     * 多分类订单以首个菜品的分类作为订单号字母。
     */
    private Category resolveFirstCategory(List<CartItem> cartItems, Map<Long, Product> productMap) {
        Product first = productMap.get(cartItems.get(0).getProductId());
        if (first == null || first.getCategoryId() == null) {
            return null;
        }
        return categoryMapper.selectById(first.getCategoryId());
    }

    /**
     * 分类名 -> 字母。未知分类兜底按分类 id 顺序映射（1→A），避免出现空字母。
     */
    private String letterOf(Category category) {
        if (category != null && StringUtils.hasText(category.getName())) {
            String letter = CATEGORY_LETTER.get(category.getName());
            if (letter != null) {
                return letter;
            }
        }
        if (category != null && category.getId() != null) {
            long index = category.getId() - 1;
            if (index >= 0 && index < 26) {
                return String.valueOf((char) ('A' + index));
            }
        }
        return "X";
    }
}