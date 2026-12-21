package com.campus.takeout.merchant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.merchant.dto.MerchantShopProfileView;
import com.campus.takeout.merchant.dto.ShopChangeField;
import com.campus.takeout.merchant.dto.ShopChangeRequestView;
import com.campus.takeout.merchant.dto.ShopProfileSnapshot;
import com.campus.takeout.merchant.dto.ShopProfileUpdateRequest;
import com.campus.takeout.merchant.entity.Merchant;
import com.campus.takeout.merchant.entity.MerchantShopChangeRequest;
import com.campus.takeout.merchant.mapper.MerchantShopChangeRequestMapper;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import com.campus.takeout.shop.service.ShopAccessService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 商家店铺资料页与资料修改申请：提交只写申请表，不直接改正式店铺资料。
 */
@Service
public class MerchantShopChangeService {

    private final ShopAccessService shopAccessService;
    private final ShopMapper shopMapper;
    private final MerchantShopChangeRequestMapper changeRequestMapper;
    private final ShopChangeSupport support;

    public MerchantShopChangeService(ShopAccessService shopAccessService, ShopMapper shopMapper,
                                     MerchantShopChangeRequestMapper changeRequestMapper,
                                     ShopChangeSupport support) {
        this.shopAccessService = shopAccessService;
        this.shopMapper = shopMapper;
        this.changeRequestMapper = changeRequestMapper;
        this.support = support;
    }

    public MerchantShopProfileView getProfile(Long userId) {
        Merchant merchant = shopAccessService.requireApprovedMerchant(userId);
        Shop shop = requireOwnShop(merchant.getId());

        MerchantShopChangeRequest latest = latestRequest(shop.getId());
        boolean pending = latest != null && MerchantShopChangeRequest.AUDIT_PENDING.equals(latest.getAuditStatus());

        MerchantShopProfileView view = new MerchantShopProfileView();
        view.setShopId(shop.getId());
        view.setShopName(shop.getShopName());
        view.setDescription(shop.getDescription());
        view.setLogo(shop.getLogo());
        view.setAddress(shop.getAddress());
        view.setDeliveryFee(shop.getDeliveryFee());
        view.setDeliveryEnabled(shop.getDeliveryEnabled());
        view.setPickupEnabled(shop.getPickupEnabled());
        view.setBusinessStatus(shop.getBusinessStatus());
        view.setAdminControlStatus(shop.getAdminControlStatus());
        view.setAdminControlReason(shop.getAdminControlReason());
        view.setPending(pending);
        view.setCanSubmit(!pending);
        view.setLatestRequest(latest == null ? null : toView(latest));
        return view;
    }

    /**
     * 提交店铺资料修改申请：不修改正式 shop；待审核期间禁止重复提交。
     */
    @Transactional(rollbackFor = Exception.class)
    public ShopChangeRequestView submit(Long userId, ShopProfileUpdateRequest request) {
        Merchant merchant = shopAccessService.requireApprovedMerchant(userId);
        Shop shop = requireOwnShop(merchant.getId());

        if (Boolean.FALSE.equals(request.getDeliveryEnabled()) && Boolean.FALSE.equals(request.getPickupEnabled())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "商家配送与到店自取至少开启一项");
        }

        ShopProfileSnapshot oldSnapshot = ShopProfileSnapshot.fromShop(shop);
        ShopProfileSnapshot newSnapshot = support.normalize(request);
        List<ShopChangeField> changedFields = support.diff(oldSnapshot, newSnapshot);
        if (changedFields.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "店铺资料未发生变更");
        }

        Long pendingCount = changeRequestMapper.selectCount(new LambdaQueryWrapper<MerchantShopChangeRequest>()
                .eq(MerchantShopChangeRequest::getShopId, shop.getId())
                .eq(MerchantShopChangeRequest::getAuditStatus, MerchantShopChangeRequest.AUDIT_PENDING));
        if (pendingCount != null && pendingCount > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "已有待审核的修改申请，请等待审核结果");
        }

        MerchantShopChangeRequest entity = new MerchantShopChangeRequest();
        entity.setMerchantId(merchant.getId());
        entity.setShopId(shop.getId());
        entity.setOldData(support.toJson(oldSnapshot));
        entity.setNewData(support.toJson(newSnapshot));
        entity.setAuditStatus(MerchantShopChangeRequest.AUDIT_PENDING);
        try {
            changeRequestMapper.insert(entity);
        } catch (DuplicateKeyException e) {
            // 生成列唯一索引 uk_mscr_pending_shop 兜底并发重复提交
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "已有待审核的修改申请，请等待审核结果");
        }
        MerchantShopChangeRequest saved = changeRequestMapper.selectById(entity.getId());
        return toView(saved == null ? entity : saved);
    }

    public ShopChangeRequestView toView(MerchantShopChangeRequest entity) {
        ShopProfileSnapshot oldSnapshot = support.parse(entity.getOldData());
        ShopProfileSnapshot newSnapshot = support.parse(entity.getNewData());
        ShopChangeRequestView view = new ShopChangeRequestView();
        view.setId(entity.getId());
        view.setMerchantId(entity.getMerchantId());
        view.setShopId(entity.getShopId());
        view.setAuditStatus(entity.getAuditStatus());
        view.setRejectReason(entity.getRejectReason());
        view.setAuditorId(entity.getAuditorId());
        view.setAuditTime(entity.getAuditTime());
        view.setCreateTime(entity.getCreateTime());
        view.setUpdateTime(entity.getUpdateTime());
        view.setOldData(oldSnapshot);
        view.setNewData(newSnapshot);
        view.setChangedFields(support.diff(oldSnapshot, newSnapshot));
        return view;
    }

    private Shop requireOwnShop(Long merchantId) {
        List<Shop> shops = shopMapper.selectList(new LambdaQueryWrapper<Shop>()
                .eq(Shop::getMerchantId, merchantId)
                .orderByAsc(Shop::getId));
        if (shops.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "尚未创建店铺，请先创建店铺");
        }
        return shops.get(0);
    }

    private MerchantShopChangeRequest latestRequest(Long shopId) {
        List<MerchantShopChangeRequest> list = changeRequestMapper.selectList(
                new LambdaQueryWrapper<MerchantShopChangeRequest>()
                        .eq(MerchantShopChangeRequest::getShopId, shopId)
                        .orderByDesc(MerchantShopChangeRequest::getId)
                        .last("LIMIT 1"));
        return list.isEmpty() ? null : list.get(0);
    }
}
