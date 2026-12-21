package com.campus.takeout.notification.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.merchant.entity.Merchant;
import com.campus.takeout.merchant.mapper.MerchantMapper;
import com.campus.takeout.notification.entity.Notification;
import com.campus.takeout.notification.mapper.NotificationMapper;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import org.springframework.stereotype.Service;

/**
 * 站内消息通知：写入与查询。
 * <p>
 * 通知在业务事务内追加写入（下单支付、接单、评价、回复等），失败随业务一起回滚，
 * 保证「业务成功才有通知」。查询按 user_id 隔离，红点提示依据未读数轮询。
 */
@Service
public class NotificationService {

    private static final long MAX_PAGE_SIZE = 50;

    private final NotificationMapper notificationMapper;
    private final ShopMapper shopMapper;
    private final MerchantMapper merchantMapper;

    public NotificationService(NotificationMapper notificationMapper,
                               ShopMapper shopMapper,
                               MerchantMapper merchantMapper) {
        this.notificationMapper = notificationMapper;
        this.shopMapper = shopMapper;
        this.merchantMapper = merchantMapper;
    }

    /** 写入一条通知（标题/内容为业务侧文案，已通过校验）。 */
    public void notify(Long userId, String type, String title, String content,
                       String refType, Long refId) {
        if (userId == null) {
            return;
        }
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setRefType(refType);
        notification.setRefId(refId);
        notification.setIsRead(0);
        notificationMapper.insert(notification);
    }

    /**
     * 按店铺通知其商家：shopId -> merchant -> sys_user.id。
     * 商家归属查询失败时静默忽略（演示数据或店铺已下线场景不阻断主流程）。
     */
    public void notifyMerchantOfShop(Long shopId, String type, String title, String content,
                                     String refType, Long refId) {
        if (shopId == null) {
            return;
        }
        Shop shop = shopMapper.selectById(shopId);
        if (shop == null || shop.getMerchantId() == null) {
            return;
        }
        Merchant merchant = merchantMapper.selectById(shop.getMerchantId());
        if (merchant == null || merchant.getUserId() == null) {
            return;
        }
        notify(merchant.getUserId(), type, title, content, refType, refId);
    }

    /** 当前用户未读通知数（红点依据）。 */
    public long unreadCount(Long userId) {
        return notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0));
    }

    /** 当前用户通知列表，新的在前。 */
    public Page<Notification> list(Long userId, long page, long size) {
        long current = page < 1 ? 1 : page;
        long pageSize = size < 1 ? 10 : Math.min(size, MAX_PAGE_SIZE);
        return notificationMapper.selectPage(new Page<>(current, pageSize),
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getUserId, userId)
                        .orderByDesc(Notification::getCreateTime)
                        .orderByDesc(Notification::getId));
    }

    /** 标记单条已读：条件更新防止越权标记他人通知。 */
    public void markRead(Long userId, Long id) {
        notificationMapper.update(null, new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getId, id)
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0)
                .set(Notification::getIsRead, 1));
    }

    /** 全部标记已读。 */
    public void markAllRead(Long userId) {
        notificationMapper.update(null, new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0)
                .set(Notification::getIsRead, 1));
    }
}