package com.campus.takeout.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.merchant.entity.Merchant;
import com.campus.takeout.merchant.mapper.MerchantMapper;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import com.campus.takeout.user.entity.SysUser;
import com.campus.takeout.user.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 店铺可见性与商家操作资格的统一校验入口。
 * <p>
 * 学生端展示条件：商家审核通过、商家账号启用、店铺存在、管理员管控状态为 NORMAL；
 * 商家自行打烊（CLOSED）仍对学生展示并标记为打烊，但不可加购/下单。
 * 下单/加购额外要求营业状态为 OPEN。
 * </p>
 */
@Service
public class ShopAccessService {

    private final ShopMapper shopMapper;
    private final MerchantMapper merchantMapper;
    private final UserMapper userMapper;

    public ShopAccessService(ShopMapper shopMapper, MerchantMapper merchantMapper, UserMapper userMapper) {
        this.shopMapper = shopMapper;
        this.merchantMapper = merchantMapper;
        this.userMapper = userMapper;
    }

    public SysUser requireEnabledAccount(Long userId) {
        SysUser user = userId == null ? null : userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "用户不存在或已被删除");
        }
        if (user.getStatus() == null || user.getStatus() != SysUser.STATUS_ENABLED) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "账号已停用，请联系管理员");
        }
        return user;
    }

    public Merchant findMerchantByUserId(Long userId) {
        List<Merchant> merchants = merchantMapper.selectList(new LambdaQueryWrapper<Merchant>()
                .eq(Merchant::getUserId, userId)
                .orderByAsc(Merchant::getId));
        return merchants.isEmpty() ? null : merchants.get(0);
    }

    /** 商家账号启用且入驻审核通过，否则抛出明确业务错误。 */
    public Merchant requireApprovedMerchant(Long userId) {
        requireEnabledAccount(userId);
        Merchant merchant = findMerchantByUserId(userId);
        if (merchant == null) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "请先完成商家注册");
        }
        if (!Merchant.AUDIT_APPROVED.equals(merchant.getAuditStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "商家尚未通过审核，暂不能操作");
        }
        return merchant;
    }

    /**
     * 返回店铺不可接单的具体原因；满足全部条件时返回 null。
     */
    public String shopUnavailableReason(Shop shop) {
        if (shop == null) {
            return "店铺不存在";
        }
        if (Shop.ADMIN_CONTROL_FORCE_CLOSED.equals(shop.getAdminControlStatus())) {
            String reason = shop.getAdminControlReason();
            return reason == null || reason.isBlank()
                    ? "店铺已被管理员强制关闭，暂不可用"
                    : "店铺已被管理员强制关闭：" + reason;
        }
        if (!Shop.STATUS_OPEN.equals(shop.getBusinessStatus())) {
            return "店铺已打烊，暂不接单";
        }
        return merchantUnavailableReason(shop);
    }

    private String merchantUnavailableReason(Shop shop) {
        Merchant merchant = shop.getMerchantId() == null ? null : merchantMapper.selectById(shop.getMerchantId());
        if (merchant == null || !Merchant.AUDIT_APPROVED.equals(merchant.getAuditStatus())) {
            return "店铺所属商家未通过审核，暂不可用";
        }
        SysUser user = merchant.getUserId() == null ? null : userMapper.selectById(merchant.getUserId());
        if (user == null || user.getStatus() == null || user.getStatus() != SysUser.STATUS_ENABLED) {
            return "店铺所属商家账号已停用，暂不可用";
        }
        return null;
    }

    /** 商家自行打烊仍对学生可见；仅管理员强制关闭或商家/账号状态异常时隐藏。 */
    public boolean isStudentVisible(Shop shop) {
        if (shop == null) {
            return false;
        }
        if (Shop.ADMIN_CONTROL_FORCE_CLOSED.equals(shop.getAdminControlStatus())) {
            return false;
        }
        return merchantUnavailableReason(shop) == null;
    }

    /** 学生端访问不可见店铺统一按不存在处理，避免暴露下架/停用信息。 */
    public void requireStudentVisible(Shop shop) {
        if (!isStudentVisible(shop)) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
    }

    /** 下单等写操作必须给出明确不可接单原因，不能伪装成正常。 */
    public void requireOrderable(Shop shop) {
        if (shop == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        String reason = shopUnavailableReason(shop);
        if (reason != null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), reason);
        }
    }

    /**
     * 当前满足学生端展示条件的全部店铺 id（包含商家自行打烊的店铺）。
     */
    public List<Long> visibleShopIds() {
        return collectShopIds(false);
    }

    /**
     * 当前可接单的店铺 id（在展示条件基础上要求营业中），供 AI 推荐等下单场景使用。
     */
    public List<Long> orderableShopIds() {
        return collectShopIds(true);
    }

    private List<Long> collectShopIds(boolean onlyOpen) {
        List<Shop> candidates = shopMapper.selectList(new LambdaQueryWrapper<Shop>()
                .eq(onlyOpen, Shop::getBusinessStatus, Shop.STATUS_OPEN)
                .and(w -> w.isNull(Shop::getAdminControlStatus)
                        .or().eq(Shop::getAdminControlStatus, Shop.ADMIN_CONTROL_NORMAL)));
        if (candidates.isEmpty()) {
            return List.of();
        }

        Set<Long> merchantIds = candidates.stream()
                .map(Shop::getMerchantId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (merchantIds.isEmpty()) {
            return List.of();
        }
        Map<Long, Merchant> merchantMap = new HashMap<>();
        for (Merchant merchant : merchantMapper.selectBatchIds(merchantIds)) {
            if (Merchant.AUDIT_APPROVED.equals(merchant.getAuditStatus())) {
                merchantMap.put(merchant.getId(), merchant);
            }
        }
        if (merchantMap.isEmpty()) {
            return List.of();
        }

        Set<Long> userIds = merchantMap.values().stream()
                .map(Merchant::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> enabledUserIds = userIds.isEmpty() ? Set.of()
                : userMapper.selectBatchIds(userIds).stream()
                        .filter(u -> u.getStatus() != null && u.getStatus() == SysUser.STATUS_ENABLED)
                        .map(SysUser::getId)
                        .collect(Collectors.toSet());

        List<Long> result = new ArrayList<>();
        for (Shop shop : candidates) {
            Merchant merchant = merchantMap.get(shop.getMerchantId());
            if (merchant != null && enabledUserIds.contains(merchant.getUserId())) {
                result.add(shop.getId());
            }
        }
        return result;
    }
}
