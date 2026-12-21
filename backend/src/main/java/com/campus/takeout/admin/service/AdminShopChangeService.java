package com.campus.takeout.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.admin.dto.AdminShopChangeDetailView;
import com.campus.takeout.admin.dto.AdminShopChangeRequestView;
import com.campus.takeout.admin.entity.AdminOperationLog;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.merchant.dto.ShopChangeField;
import com.campus.takeout.merchant.dto.ShopProfileSnapshot;
import com.campus.takeout.merchant.entity.Merchant;
import com.campus.takeout.merchant.entity.MerchantShopChangeRequest;
import com.campus.takeout.merchant.mapper.MerchantMapper;
import com.campus.takeout.merchant.mapper.MerchantShopChangeRequestMapper;
import com.campus.takeout.merchant.service.ShopChangeSupport;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import com.campus.takeout.user.entity.SysUser;
import com.campus.takeout.user.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 管理端店铺资料修改审核：分页、详情、通过/驳回。
 */
@Service
public class AdminShopChangeService {

    private static final long MAX_PAGE_SIZE = 50;

    private final MerchantShopChangeRequestMapper changeRequestMapper;
    private final MerchantMapper merchantMapper;
    private final ShopMapper shopMapper;
    private final UserMapper userMapper;
    private final AdminOperationLogService logService;
    private final ShopChangeSupport support;

    public AdminShopChangeService(MerchantShopChangeRequestMapper changeRequestMapper,
                                  MerchantMapper merchantMapper, ShopMapper shopMapper, UserMapper userMapper,
                                  AdminOperationLogService logService, ShopChangeSupport support) {
        this.changeRequestMapper = changeRequestMapper;
        this.merchantMapper = merchantMapper;
        this.shopMapper = shopMapper;
        this.userMapper = userMapper;
        this.logService = logService;
        this.support = support;
    }

    public Page<AdminShopChangeRequestView> page(String keyword, String auditStatus, long page, long size) {
        long current = page < 1 ? 1 : page;
        long pageSize = size < 1 ? 10 : Math.min(size, MAX_PAGE_SIZE);
        String kw = keyword == null ? null : keyword.trim();

        LambdaQueryWrapper<MerchantShopChangeRequest> wrapper = new LambdaQueryWrapper<MerchantShopChangeRequest>()
                .eq(StringUtils.hasText(auditStatus), MerchantShopChangeRequest::getAuditStatus, auditStatus)
                .orderByDesc(MerchantShopChangeRequest::getId);

        if (StringUtils.hasText(kw)) {
            Set<Long> merchantIds = merchantMapper.selectList(new LambdaQueryWrapper<Merchant>()
                            .select(Merchant::getId)
                            .and(w -> w.like(Merchant::getMerchantName, kw).or().like(Merchant::getContactPhone, kw)))
                    .stream().map(Merchant::getId).collect(Collectors.toSet());
            Set<Long> shopIds = shopMapper.selectList(new LambdaQueryWrapper<Shop>()
                            .select(Shop::getId)
                            .like(Shop::getShopName, kw))
                    .stream().map(Shop::getId).collect(Collectors.toSet());
            if (merchantIds.isEmpty() && shopIds.isEmpty()) {
                return new Page<>(current, pageSize, 0);
            }
            wrapper.and(w -> {
                boolean hasShop = !shopIds.isEmpty();
                boolean hasMerchant = !merchantIds.isEmpty();
                if (hasShop) {
                    w.in(MerchantShopChangeRequest::getShopId, shopIds);
                }
                if (hasMerchant) {
                    if (hasShop) {
                        w.or();
                    }
                    w.in(MerchantShopChangeRequest::getMerchantId, merchantIds);
                }
            });
        }

        Page<MerchantShopChangeRequest> source = changeRequestMapper.selectPage(new Page<>(current, pageSize), wrapper);
        Page<AdminShopChangeRequestView> result = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        List<MerchantShopChangeRequest> records = source.getRecords();
        if (records.isEmpty()) {
            result.setRecords(List.of());
            return result;
        }

        Set<Long> merchantIdSet = records.stream().map(MerchantShopChangeRequest::getMerchantId)
                .filter(Objects::nonNull).collect(Collectors.toCollection(HashSet::new));
        Set<Long> shopIdSet = records.stream().map(MerchantShopChangeRequest::getShopId)
                .filter(Objects::nonNull).collect(Collectors.toCollection(HashSet::new));
        Map<Long, Merchant> merchantMap = merchantIdSet.isEmpty() ? Map.of()
                : merchantMapper.selectBatchIds(merchantIdSet).stream()
                        .collect(Collectors.toMap(Merchant::getId, Function.identity()));
        Map<Long, Shop> shopMap = shopIdSet.isEmpty() ? Map.of()
                : shopMapper.selectBatchIds(shopIdSet).stream()
                        .collect(Collectors.toMap(Shop::getId, Function.identity()));

        result.setRecords(records.stream().map(entity -> {
            Merchant merchant = merchantMap.get(entity.getMerchantId());
            Shop shop = shopMap.get(entity.getShopId());
            ShopProfileSnapshot oldSnap = support.parse(entity.getOldData());
            ShopProfileSnapshot newSnap = support.parse(entity.getNewData());
            AdminShopChangeRequestView view = new AdminShopChangeRequestView();
            view.setId(entity.getId());
            view.setMerchantId(entity.getMerchantId());
            view.setMerchantName(merchant == null ? null : merchant.getMerchantName());
            view.setContactPhone(merchant == null ? null : merchant.getContactPhone());
            view.setShopId(entity.getShopId());
            view.setShopName(shop == null ? null : shop.getShopName());
            view.setAuditStatus(entity.getAuditStatus());
            view.setRejectReason(entity.getRejectReason());
            view.setChangedFields(support.diff(oldSnap, newSnap));
            view.setCreateTime(entity.getCreateTime());
            view.setAuditTime(entity.getAuditTime());
            return view;
        }).collect(Collectors.toList()));
        return result;
    }

    public AdminShopChangeDetailView detail(Long id) {
        MerchantShopChangeRequest entity = changeRequestMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        Merchant merchant = entity.getMerchantId() == null ? null : merchantMapper.selectById(entity.getMerchantId());
        Shop shop = entity.getShopId() == null ? null : shopMapper.selectById(entity.getShopId());
        ShopProfileSnapshot oldSnap = support.parse(entity.getOldData());
        ShopProfileSnapshot newSnap = support.parse(entity.getNewData());
        List<ShopChangeField> changedFields = support.diff(oldSnap, newSnap);
        SysUser auditor = entity.getAuditorId() == null ? null : userMapper.selectById(entity.getAuditorId());

        AdminShopChangeDetailView view = new AdminShopChangeDetailView();
        view.setId(entity.getId());
        view.setMerchantId(entity.getMerchantId());
        view.setMerchantName(merchant == null ? null : merchant.getMerchantName());
        view.setContactPhone(merchant == null ? null : merchant.getContactPhone());
        view.setShopId(entity.getShopId());
        view.setShopName(shop == null ? null : shop.getShopName());
        if (shop != null) {
            view.setBusinessStatus(shop.getBusinessStatus());
            view.setAdminControlStatus(shop.getAdminControlStatus());
            view.setAdminControlReason(shop.getAdminControlReason());
        }
        view.setAuditStatus(entity.getAuditStatus());
        view.setRejectReason(entity.getRejectReason());
        view.setAuditorId(entity.getAuditorId());
        view.setAuditorName(auditor == null ? null : auditor.getUsername());
        view.setAuditTime(entity.getAuditTime());
        view.setCreateTime(entity.getCreateTime());
        view.setOldData(oldSnap);
        view.setNewData(newSnap);
        view.setChangedFields(changedFields);
        return view;
    }

    /**
     * 审核店铺资料修改申请：通过时在同一事务内更新申请与正式店铺；驳回只写申请。
     * 采用条件 UPDATE 防并发重复审核。
     */
    @Transactional(rollbackFor = Exception.class)
    public AdminShopChangeDetailView audit(Long id, String auditStatus, String rejectReason, Long operatorId) {
        if (!MerchantShopChangeRequest.AUDIT_APPROVED.equals(auditStatus)
                && !MerchantShopChangeRequest.AUDIT_REJECTED.equals(auditStatus)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "审核结果不合法");
        }
        MerchantShopChangeRequest entity = changeRequestMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if (!MerchantShopChangeRequest.AUDIT_PENDING.equals(entity.getAuditStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该申请已审核，请勿重复操作");
        }

        String reason = rejectReason == null ? null : rejectReason.trim();
        if (MerchantShopChangeRequest.AUDIT_REJECTED.equals(auditStatus) && !StringUtils.hasText(reason)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "驳回时必须填写驳回原因");
        }
        LocalDateTime now = LocalDateTime.now();

        if (MerchantShopChangeRequest.AUDIT_APPROVED.equals(auditStatus)) {
            ShopProfileSnapshot newSnap = support.parse(entity.getNewData());
            if (newSnap == null || !StringUtils.hasText(newSnap.getShopName())
                    || !StringUtils.hasText(newSnap.getAddress())) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "申请资料不完整，无法通过审核");
            }
            if (!Boolean.TRUE.equals(newSnap.getDeliveryEnabled()) && !Boolean.TRUE.equals(newSnap.getPickupEnabled())) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "商家配送与到店自取至少开启一项");
            }
            int rows = changeRequestMapper.update(null, new LambdaUpdateWrapper<MerchantShopChangeRequest>()
                    .eq(MerchantShopChangeRequest::getId, id)
                    .eq(MerchantShopChangeRequest::getAuditStatus, MerchantShopChangeRequest.AUDIT_PENDING)
                    .set(MerchantShopChangeRequest::getAuditStatus, MerchantShopChangeRequest.AUDIT_APPROVED)
                    .set(MerchantShopChangeRequest::getRejectReason, null)
                    .set(MerchantShopChangeRequest::getAuditorId, operatorId)
                    .set(MerchantShopChangeRequest::getAuditTime, now));
            if (rows == 0) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "申请状态已变更，请刷新后重试");
            }
            int shopRows = shopMapper.update(null, new LambdaUpdateWrapper<Shop>()
                    .eq(Shop::getId, entity.getShopId())
                    .set(Shop::getShopName, newSnap.getShopName().trim())
                    .set(Shop::getDescription, StringUtils.hasText(newSnap.getDescription())
                            ? newSnap.getDescription().trim() : null)
                    .set(Shop::getLogo, StringUtils.hasText(newSnap.getLogo())
                            ? newSnap.getLogo().trim() : null)
                    .set(Shop::getAddress, newSnap.getAddress().trim())
                    .set(Shop::getDeliveryFee, ShopProfileSnapshot.normalizeFee(newSnap.getDeliveryFee()))
                    .set(Shop::getDeliveryEnabled, Boolean.TRUE.equals(newSnap.getDeliveryEnabled()))
                    .set(Shop::getPickupEnabled, Boolean.TRUE.equals(newSnap.getPickupEnabled())));
            if (shopRows != 1) {
                // 店铺不存在时抛异常，事务回滚申请状态，避免申请已通过但店铺未更新
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "店铺不存在，无法完成资料更新");
            }
            logService.record(operatorId, AdminOperationLog.ACTION_AUDIT_SHOP_CHANGE,
                    AdminOperationLog.TARGET_SHOP_CHANGE, id,
                    "通过店铺资料修改申请（店铺#" + entity.getShopId() + "）");
        } else {
            int rows = changeRequestMapper.update(null, new LambdaUpdateWrapper<MerchantShopChangeRequest>()
                    .eq(MerchantShopChangeRequest::getId, id)
                    .eq(MerchantShopChangeRequest::getAuditStatus, MerchantShopChangeRequest.AUDIT_PENDING)
                    .set(MerchantShopChangeRequest::getAuditStatus, MerchantShopChangeRequest.AUDIT_REJECTED)
                    .set(MerchantShopChangeRequest::getRejectReason, reason)
                    .set(MerchantShopChangeRequest::getAuditorId, operatorId)
                    .set(MerchantShopChangeRequest::getAuditTime, now));
            if (rows == 0) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "申请状态已变更，请刷新后重试");
            }
            logService.record(operatorId, AdminOperationLog.ACTION_AUDIT_SHOP_CHANGE,
                    AdminOperationLog.TARGET_SHOP_CHANGE, id,
                    "驳回店铺资料修改申请：" + reason);
        }
        return detail(id);
    }
}
