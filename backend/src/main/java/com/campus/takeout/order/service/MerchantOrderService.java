package com.campus.takeout.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.merchant.entity.Merchant;
import com.campus.takeout.merchant.mapper.MerchantMapper;
import com.campus.takeout.order.dto.OrderDetail;
import com.campus.takeout.order.entity.OrderItem;
import com.campus.takeout.order.entity.Orders;
import com.campus.takeout.order.enums.OrderStatus;
import com.campus.takeout.order.mapper.OrderItemMapper;
import com.campus.takeout.order.mapper.OrdersMapper;
import com.campus.takeout.notification.entity.Notification;
import com.campus.takeout.notification.service.NotificationService;
import com.campus.takeout.product.mapper.ProductMapper;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import com.campus.takeout.shop.service.ShopAccessService;
import com.campus.takeout.user.entity.SysUser;
import com.campus.takeout.user.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 商家端订单管理：列表 / 接单 / 拒单 / 开始制作 / 完成。
 * <p>
 * 商家身份由 JWT userId 推导，先查 Merchant 归属再查其下店铺，按店铺过滤订单，
 * 与统计模块 {@code StatisticsService} 的归属校验保持一致，保证数据越权不可见。
 * <p>
 * 状态迁移全部用带条件的 UPDATE 完成（乐观锁思想），并发/重复点击时第二个请求
 * 影响 0 行直接失败，避免脏写。
 */
@Service
public class MerchantOrderService {

    private static final long MAX_PAGE_SIZE = 50;

    private final OrdersMapper ordersMapper;
    private final OrderItemMapper orderItemMapper;
    private final ShopMapper shopMapper;
    private final MerchantMapper merchantMapper;
    private final UserMapper userMapper;
    private final ProductMapper productMapper;
    private final ShopAccessService shopAccessService;
    private final NotificationService notificationService;

    public MerchantOrderService(OrdersMapper ordersMapper,
                                OrderItemMapper orderItemMapper,
                                ShopMapper shopMapper,
                                MerchantMapper merchantMapper,
                                UserMapper userMapper,
                                ProductMapper productMapper,
                                ShopAccessService shopAccessService,
                                NotificationService notificationService) {
        this.ordersMapper = ordersMapper;
        this.orderItemMapper = orderItemMapper;
        this.shopMapper = shopMapper;
        this.merchantMapper = merchantMapper;
        this.userMapper = userMapper;
        this.productMapper = productMapper;
        this.shopAccessService = shopAccessService;
        this.notificationService = notificationService;
    }

    /**
     * 商家订单分页列表。status 为空时返回全部，非法状态忽略筛选（不抛错）。
     */
    public Page<OrderDetail> list(Long userId, String status, long page, long size) {
        long current = page < 1 ? 1 : page;
        long pageSize = size < 1 ? 10 : Math.min(size, MAX_PAGE_SIZE);
        List<Long> shopIds = shopIdsOf(userId);
        if (shopIds.isEmpty()) {
            return new Page<>(current, pageSize, 0);
        }

        OrderStatus statusEnum = parseStatus(status);
        LambdaQueryWrapper<Orders> wrapper = new LambdaQueryWrapper<Orders>()
                .in(Orders::getShopId, shopIds)
                .eq(statusEnum != null, Orders::getOrderStatus, statusEnum)
                .orderByDesc(Orders::getCreateTime)
                .orderByDesc(Orders::getId);

        Page<Orders> orderPage = ordersMapper.selectPage(new Page<>(current, pageSize), wrapper);
        List<Orders> orders = orderPage.getRecords();
        if (orders.isEmpty()) {
            return new Page<>(current, pageSize, orderPage.getTotal());
        }

        List<Long> orderIds = orders.stream().map(Orders::getId).toList();
        List<OrderItem> allItems = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .in(OrderItem::getOrderId, orderIds)
                .orderByAsc(OrderItem::getId));
        Map<Long, List<OrderItem>> itemsByOrder = new HashMap<>();
        for (OrderItem item : allItems) {
            itemsByOrder.computeIfAbsent(item.getOrderId(), k -> new ArrayList<>()).add(item);
        }

        Map<Long, String> shopNames = new HashMap<>();
        List<Long> distinctShopIds = orders.stream().map(Orders::getShopId).distinct().toList();
        for (Shop shop : shopMapper.selectBatchIds(distinctShopIds)) {
            shopNames.put(shop.getId(), shop.getShopName());
        }

        Map<Long, SysUser> usersById = new HashMap<>();
        List<Long> distinctUserIds = orders.stream().map(Orders::getUserId).distinct().toList();
        for (SysUser user : userMapper.selectBatchIds(distinctUserIds)) {
            usersById.put(user.getId(), user);
        }

        List<OrderDetail> details = new ArrayList<>(orders.size());
        for (Orders order : orders) {
            OrderDetail detail = OrderDetail.from(order, shopNames.get(order.getShopId()),
                    itemsByOrder.getOrDefault(order.getId(), List.of()));
            fillReceiver(detail, usersById.get(order.getUserId()));
            details.add(detail);
        }

        Page<OrderDetail> result = new Page<>(current, pageSize, orderPage.getTotal());
        result.setRecords(details);
        return result;
    }

    /** 接单：仅 PENDING_ACCEPT 且未接单时可操作，写入接单时间。 */
    @Transactional(rollbackFor = Exception.class)
    public OrderDetail accept(Long userId, Long orderId) {
        Orders order = requireMerchantOrder(userId, orderId);
        if (order.getOrderStatus() != OrderStatus.PENDING_ACCEPT) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "仅待接单订单可以接单");
        }
        if (order.getAcceptTime() != null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "订单已接单，请勿重复操作");
        }
        int rows = ordersMapper.update(null, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, orderId)
                .eq(Orders::getOrderStatus, OrderStatus.PENDING_ACCEPT)
                .isNull(Orders::getAcceptTime)
                .set(Orders::getAcceptTime, LocalDateTime.now()));
        if (rows != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "订单状态已变更，请刷新后重试");
        }
        notifyStudent(order, Notification.TYPE_ORDER_ACCEPTED, "订单已接单",
                "订单 " + order.getOrderNo() + " 已被商家接单，正在为你准备");
        return detailOf(ordersMapper.selectById(orderId));
    }

    /** 拒单：仅 PENDING_ACCEPT 且未接单时可操作，回补库存并记录原因。 */
    @Transactional(rollbackFor = Exception.class)
    public OrderDetail reject(Long userId, Long orderId, String reason) {
        Orders order = requireMerchantOrder(userId, orderId);
        if (order.getOrderStatus() != OrderStatus.PENDING_ACCEPT) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "仅待接单订单可以拒单");
        }
        if (order.getAcceptTime() != null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "订单已接单，不能再拒单");
        }
        String finalReason = reason == null ? null : reason.trim();
        if (!StringUtils.hasText(finalReason)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请填写拒单原因");
        }
        int rows = ordersMapper.update(null, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, orderId)
                .eq(Orders::getOrderStatus, OrderStatus.PENDING_ACCEPT)
                .isNull(Orders::getAcceptTime)
                .set(Orders::getOrderStatus, OrderStatus.REJECTED)
                .set(Orders::getRejectReason, finalReason));
        if (rows != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "订单状态已变更，请刷新后重试");
        }
        // 拒单等同于订单不再履约，回补下单时扣减的库存（与用户取消一致）。
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId));
        for (OrderItem item : items) {
            productMapper.restoreStock(item.getProductId(), item.getQuantity());
        }
        notifyStudent(order, Notification.TYPE_ORDER_REJECTED, "订单被拒单",
                "订单 " + order.getOrderNo() + " 已被商家拒单"
                        + (finalReason != null ? "，原因：" + finalReason : ""));
        return detailOf(ordersMapper.selectById(orderId));
    }

    /** 开始制作：仅已接单（accept_time 非空）且仍处于 PENDING_ACCEPT 时可操作。 */
    @Transactional(rollbackFor = Exception.class)
    public OrderDetail prepare(Long userId, Long orderId) {
        Orders order = requireMerchantOrder(userId, orderId);
        if (order.getOrderStatus() != OrderStatus.PENDING_ACCEPT || order.getAcceptTime() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请先接单再开始制作");
        }
        if (order.getPrepareTime() != null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "订单已在制作中");
        }
        int rows = ordersMapper.update(null, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, orderId)
                .eq(Orders::getOrderStatus, OrderStatus.PENDING_ACCEPT)
                .isNotNull(Orders::getAcceptTime)
                .isNull(Orders::getPrepareTime)
                .set(Orders::getOrderStatus, OrderStatus.PREPARING)
                .set(Orders::getPrepareTime, LocalDateTime.now()));
        if (rows != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "订单状态已变更，请刷新后重试");
        }
        notifyStudent(order, Notification.TYPE_ORDER_PREPARING, "订单制作中",
                "订单 " + order.getOrderNo() + " 已开始制作，请耐心等待");
        return detailOf(ordersMapper.selectById(orderId));
    }

    /** 完成订单：仅 PREPARING 状态可操作。 */
    @Transactional(rollbackFor = Exception.class)
    public OrderDetail complete(Long userId, Long orderId) {
        Orders order = requireMerchantOrder(userId, orderId);
        if (order.getOrderStatus() != OrderStatus.PREPARING) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "仅制作中的订单可以完成");
        }
        int rows = ordersMapper.update(null, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, orderId)
                .eq(Orders::getOrderStatus, OrderStatus.PREPARING)
                .set(Orders::getOrderStatus, OrderStatus.COMPLETED)
                .set(Orders::getFinishTime, LocalDateTime.now()));
        if (rows != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "订单状态已变更，请刷新后重试");
        }
        notifyStudent(order, Notification.TYPE_ORDER_COMPLETED, "订单已完成",
                "订单 " + order.getOrderNo() + " 已完成，请确认收货或取餐");
        return detailOf(ordersMapper.selectById(orderId));
    }

    /** 查询当前商家名下的店铺 id 列表，要求账号启用且入驻审核通过。 */
    private List<Long> shopIdsOf(Long userId) {
        Merchant merchant = shopAccessService.requireApprovedMerchant(userId);
        List<Shop> shops = shopMapper.selectList(new LambdaQueryWrapper<Shop>()
                .eq(Shop::getMerchantId, merchant.getId()));
        return shops.stream().map(Shop::getId).toList();
    }

    /** 校验订单归属：不存在或不属于当前商家名下的订单一律拒绝。 */
    private Orders requireMerchantOrder(Long userId, Long orderId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if (!shopIdsOf(userId).contains(order.getShopId())) {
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
        fillReceiver(detail, userMapper.selectById(order.getUserId()));
        return detail;
    }

    /** 通知下单学生订单状态变更。 */
    private void notifyStudent(Orders order, String type, String title, String content) {
        notificationService.notify(order.getUserId(), type, title, content,
                Notification.REF_ORDER, order.getId());
    }

    private void fillReceiver(OrderDetail detail, SysUser user) {
        if (user == null) {
            return;
        }
        detail.setReceiverName(user.getNickname());
        detail.setReceiverPhone(maskPhone(user.getPhone()));
    }

    /** 手机号脱敏：13812345678 -> 138****5678，短号不脱敏。 */
    private String maskPhone(String phone) {
        if (!StringUtils.hasText(phone) || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    private OrderStatus parseStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return null;
        }
        try {
            return OrderStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}