package com.campus.takeout.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.merchant.entity.Merchant;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.campus.takeout.order.dto.ReviewView;
import com.campus.takeout.order.entity.OrderItem;
import com.campus.takeout.order.entity.Orders;
import com.campus.takeout.order.entity.Review;
import com.campus.takeout.order.mapper.OrderItemMapper;
import com.campus.takeout.order.mapper.OrdersMapper;
import com.campus.takeout.order.mapper.ReviewMapper;
import com.campus.takeout.notification.entity.Notification;
import com.campus.takeout.notification.service.NotificationService;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 评价查询与商家回复。
 * <p>
 * review 表按菜品逐行存储，本服务对外统一按订单聚合：学生端店铺评价列表、
 * 商家端评价管理列表都以「一单一条」呈现，菜品逐项评分放进 items。
 * <p>
 * 商家回复沿用 {@link ShopAccessService} 的归属校验（userId -> Merchant -> Shop），
 * 与订单管理保持一致，避免越权查看或回复其它店铺的评价。
 */
@Service
public class ReviewService {

    private static final long MAX_PAGE_SIZE = 50;

    private final ReviewMapper reviewMapper;
    private final OrdersMapper ordersMapper;
    private final OrderItemMapper orderItemMapper;
    private final ShopMapper shopMapper;
    private final UserMapper userMapper;
    private final ShopAccessService shopAccessService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public ReviewService(ReviewMapper reviewMapper,
                         OrdersMapper ordersMapper,
                         OrderItemMapper orderItemMapper,
                         ShopMapper shopMapper,
                         UserMapper userMapper,
                         ShopAccessService shopAccessService,
                         NotificationService notificationService,
                         ObjectMapper objectMapper) {
        this.reviewMapper = reviewMapper;
        this.ordersMapper = ordersMapper;
        this.orderItemMapper = orderItemMapper;
        this.shopMapper = shopMapper;
        this.userMapper = userMapper;
        this.shopAccessService = shopAccessService;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    /** 学生端店铺评价列表（按订单聚合分页）。 */
    public Page<ReviewView> listShopReviews(Long shopId, long page, long size) {
        long current = page < 1 ? 1 : page;
        long pageSize = size < 1 ? 10 : Math.min(size, MAX_PAGE_SIZE);

        Shop shop = shopMapper.selectById(shopId);
        if (shop == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }

        List<Review> reviews = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getShopId, shopId)
                .orderByDesc(Review::getCreateTime)
                .orderByDesc(Review::getId));
        return paginateGrouped(reviews, current, pageSize);
    }

    /** 商家端本店评价列表（按订单聚合分页）。 */
    public Page<ReviewView> listMerchantReviews(Long userId, long page, long size) {
        long current = page < 1 ? 1 : page;
        long pageSize = size < 1 ? 10 : Math.min(size, MAX_PAGE_SIZE);

        List<Long> shopIds = shopIdsOf(userId);
        if (shopIds.isEmpty()) {
            return new Page<>(current, pageSize, 0);
        }

        List<Review> reviews = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .in(Review::getShopId, shopIds)
                .orderByDesc(Review::getCreateTime)
                .orderByDesc(Review::getId));
        return paginateGrouped(reviews, current, pageSize);
    }

    /** 学生端「我的评价」列表（当前用户已提交的评价，按订单聚合分页）。 */
    public Page<ReviewView> listMyReviews(Long userId, long page, long size) {
        long current = page < 1 ? 1 : page;
        long pageSize = size < 1 ? 10 : Math.min(size, MAX_PAGE_SIZE);

        List<Review> reviews = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getUserId, userId)
                .orderByDesc(Review::getCreateTime)
                .orderByDesc(Review::getId));
        return paginateGrouped(reviews, current, pageSize);
    }

    /** 商家回复某订单的评价：同一订单下所有菜品评价记录一并更新回复。 */
    @Transactional(rollbackFor = Exception.class)
    public ReviewView reply(Long userId, Long orderId, String replyText) {
        String reply = replyText == null ? "" : replyText.trim();
        if (!StringUtils.hasText(reply)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请填写回复内容");
        }
        if (reply.length() > 500) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "回复内容最多 500 字");
        }

        List<Review> reviews = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getOrderId, orderId)
                .orderByAsc(Review::getId));
        if (reviews.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该订单暂无评价");
        }

        // 越权校验直接基于评价所属店铺，避免依赖 orders 表
        // （AI 演示评分数据的 order_id 为虚拟值，orders 表中并不存在）
        Long shopId = reviews.get(0).getShopId();
        if (!shopIdsOf(userId).contains(shopId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权操作该订单");
        }

        LocalDateTime now = LocalDateTime.now();
        reviewMapper.update(null, new LambdaUpdateWrapper<Review>()
                .eq(Review::getOrderId, orderId)
                .set(Review::getReply, reply)
                .set(Review::getReplyTime, now));

        // 上面查询到的 reviews 是更新前的快照，reply 仍为空，这里回填后再构建视图返回
        ReviewView view = toView(orderId, reviews);
        view.setReply(reply);
        view.setReplyTime(now);
        enrich(List.of(view));

        notificationService.notify(reviews.get(0).getUserId(),
                Notification.TYPE_REVIEW_REPLIED, "评价收到商家回复",
                "你关于订单的评价收到商家回复：" + (reply.length() > 50 ? reply.substring(0, 50) + "…" : reply),
                Notification.REF_REVIEW, orderId);
        return view;
    }

    /** 按订单分组后做内存分页（先按创建时间倒序分组，再对订单切片）。 */
    private Page<ReviewView> paginateGrouped(List<Review> reviews, long current, long pageSize) {
        Map<Long, List<Review>> grouped = new LinkedHashMap<>();
        for (Review review : reviews) {
            grouped.computeIfAbsent(review.getOrderId(), k -> new ArrayList<>()).add(review);
        }

        List<Long> orderIds = new ArrayList<>(grouped.keySet());
        long total = orderIds.size();
        int from = (int) Math.min((current - 1) * pageSize, total);
        int to = (int) Math.min(from + pageSize, total);

        List<ReviewView> views = new ArrayList<>();
        for (Long orderId : orderIds.subList(from, to)) {
            views.add(toView(orderId, grouped.get(orderId)));
        }
        enrich(views);

        Page<ReviewView> result = new Page<>(current, pageSize, total);
        result.setRecords(views);
        return result;
    }

    private ReviewView toView(Long orderId, List<Review> reviews) {
        ReviewView view = new ReviewView();
        view.setOrderId(orderId);

        List<ReviewView.ItemRating> items = new ArrayList<>(reviews.size());
        for (Review review : reviews) {
            ReviewView.ItemRating item = new ReviewView.ItemRating();
            item.setProductId(review.getProductId());
            item.setRating(review.getRating());
            items.add(item);
        }
        view.setItems(items);

        Review first = reviews.get(0);
        view.setShopId(first.getShopId());
        view.setUserId(first.getUserId());
        view.setCreateTime(first.getCreateTime());
        for (Review review : reviews) {
            if (review.getContent() != null) {
                view.setContent(review.getContent());
                break;
            }
        }
        for (Review review : reviews) {
            if (review.getImages() != null) {
                view.setImages(parseImages(review.getImages()));
                break;
            }
        }
        for (Review review : reviews) {
            if (review.getReply() != null) {
                view.setReply(review.getReply());
                view.setReplyTime(review.getReplyTime());
                break;
            }
        }
        return view;
    }

    /** 解析评价图片 JSON 数组；解析失败返回空列表，避免影响评价列表整体展示。 */
    private List<String> parseImages(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    /** 批量补齐：订单号、评价用户昵称、菜品名称快照。 */
    private void enrich(List<ReviewView> views) {
        if (views.isEmpty()) {
            return;
        }

        List<Long> orderIds = views.stream().map(ReviewView::getOrderId).distinct().toList();
        Map<Long, String> orderNos = new HashMap<>();
        for (Orders order : ordersMapper.selectBatchIds(orderIds)) {
            orderNos.put(order.getId(), order.getOrderNo());
        }

        List<Long> userIds = views.stream().map(ReviewView::getUserId).distinct().toList();
        Map<Long, String> nicknames = new HashMap<>();
        for (SysUser user : userMapper.selectBatchIds(userIds)) {
            nicknames.put(user.getId(), user.getNickname());
        }

        List<Long> shopIds = views.stream().map(ReviewView::getShopId).distinct().toList();
        Map<Long, String> shopNames = new HashMap<>();
        for (Shop shop : shopMapper.selectBatchIds(shopIds)) {
            shopNames.put(shop.getId(), shop.getShopName());
        }

        Map<String, String> productNames = new HashMap<>();
        for (OrderItem item : orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .in(OrderItem::getOrderId, orderIds))) {
            productNames.put(item.getOrderId() + ":" + item.getProductId(), item.getProductName());
        }

        for (ReviewView view : views) {
            view.setOrderNo(orderNos.get(view.getOrderId()));
            view.setShopName(shopNames.get(view.getShopId()));
            view.setUserNickname(nicknames.get(view.getUserId()));
            for (ReviewView.ItemRating item : view.getItems()) {
                item.setProductName(productNames.get(view.getOrderId() + ":" + item.getProductId()));
            }
        }
    }

    /** 查询当前商家名下的店铺 id 列表，要求账号启用且入驻审核通过。 */
    private List<Long> shopIdsOf(Long userId) {
        Merchant merchant = shopAccessService.requireApprovedMerchant(userId);
        List<Shop> shops = shopMapper.selectList(new LambdaQueryWrapper<Shop>()
                .eq(Shop::getMerchantId, merchant.getId()));
        return shops.stream().map(Shop::getId).toList();
    }
}