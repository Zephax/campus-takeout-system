package com.campus.takeout.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.admin.dto.MerchantView;
import com.campus.takeout.admin.entity.AdminOperationLog;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.merchant.entity.Merchant;
import com.campus.takeout.merchant.mapper.MerchantMapper;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import com.campus.takeout.user.entity.SysUser;
import com.campus.takeout.user.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 管理端商家管理：分页查询、入驻审核与营业状态控制。
 */
@Service
public class AdminMerchantService {

    /** 单页上限，防止前端传 size=999999 拖垮数据库 */
    private static final long MAX_PAGE_SIZE = 50;

    private final MerchantMapper merchantMapper;
    private final UserMapper userMapper;
    private final ShopMapper shopMapper;
    private final AdminOperationLogService logService;

    public AdminMerchantService(MerchantMapper merchantMapper, UserMapper userMapper, ShopMapper shopMapper,
                                AdminOperationLogService logService) {
        this.merchantMapper = merchantMapper;
        this.userMapper = userMapper;
        this.shopMapper = shopMapper;
        this.logService = logService;
    }

    /**
     * 分页查询商家，支持名称/店铺/电话关键字与审核状态过滤，按 merchant.id 倒序。
     * 商家表不带账号与店铺信息，这里按页批量补齐，避免逐条查询。
     */
    public Page<MerchantView> page(String keyword, String auditStatus, long page, long size) {
        long current = page < 1 ? 1 : page;
        long pageSize = size < 1 ? 10 : Math.min(size, MAX_PAGE_SIZE);
        String kw = keyword == null ? null : keyword.trim();

        LambdaQueryWrapper<Merchant> wrapper = new LambdaQueryWrapper<Merchant>()
                .eq(StringUtils.hasText(auditStatus), Merchant::getAuditStatus, auditStatus)
                .orderByDesc(Merchant::getId);

        if (StringUtils.hasText(kw)) {
            Set<Long> merchantIdsByShop = merchantIdsByShopName(kw);
            wrapper.and(w -> {
                w.like(Merchant::getMerchantName, kw)
                        .or().like(Merchant::getContactPhone, kw);
                if (!merchantIdsByShop.isEmpty()) {
                    w.or().in(Merchant::getId, merchantIdsByShop);
                }
            });
        }

        Page<Merchant> merchantPage = merchantMapper.selectPage(new Page<>(current, pageSize), wrapper);
        return toViewPage(merchantPage);
    }

    /**
     * 入驻审核。驳回时同步关店，避免未通过审核的商家继续接单。
     * 驳回必填原因；通过时清空 reject_reason。采用「读取旧值 → 条件 UPDATE」防并发。
     */
    @Transactional
    public MerchantView audit(Long id, String auditStatus, String rejectReason, Long operatorId) {
        if (!Merchant.AUDIT_APPROVED.equals(auditStatus) && !Merchant.AUDIT_REJECTED.equals(auditStatus)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "审核结果不合法");
        }
        Merchant merchant = merchantMapper.selectById(id);
        if (merchant == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if (auditStatus.equals(merchant.getAuditStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "商家已处于该审核状态");
        }

        String reason = rejectReason == null ? null : rejectReason.trim();
        if (Merchant.AUDIT_REJECTED.equals(auditStatus) && !StringUtils.hasText(reason)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "驳回时必须填写驳回原因");
        }
        String finalReason = Merchant.AUDIT_APPROVED.equals(auditStatus) ? null : reason;

        int rows = merchantMapper.update(null, new LambdaUpdateWrapper<Merchant>()
                .eq(Merchant::getId, id)
                .eq(Merchant::getAuditStatus, merchant.getAuditStatus())
                .set(Merchant::getAuditStatus, auditStatus)
                .set(Merchant::getRejectReason, finalReason));
        if (rows == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "商家审核状态已变更，请刷新后重试");
        }
        merchant.setAuditStatus(auditStatus);
        merchant.setRejectReason(finalReason);

        if (Merchant.AUDIT_REJECTED.equals(auditStatus)) {
            shopMapper.update(null, new LambdaUpdateWrapper<Shop>()
                    .eq(Shop::getMerchantId, id)
                    .ne(Shop::getBusinessStatus, Shop.STATUS_CLOSED)
                    .set(Shop::getBusinessStatus, Shop.STATUS_CLOSED));
        }

        logService.record(operatorId, AdminOperationLog.ACTION_AUDIT_MERCHANT, AdminOperationLog.TARGET_MERCHANT, id,
                Merchant.AUDIT_APPROVED.equals(auditStatus) ? "审核通过" : "驳回：" + reason);
        return buildView(merchant);
    }

    /**
     * 控制已通过审核商家的营业状态；未审核或尚未创建店铺的商家不允许操作。
     * 目标值与当前值相同时幂等返回；否则采用「读取旧值 → 条件 UPDATE」防并发。
     */
    @Transactional
    public MerchantView updateShopStatus(Long id, String businessStatus, Long operatorId) {
        if (!Shop.STATUS_OPEN.equals(businessStatus) && !Shop.STATUS_CLOSED.equals(businessStatus)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "营业状态不合法");
        }
        Merchant merchant = merchantMapper.selectById(id);
        if (merchant == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if (!Merchant.AUDIT_APPROVED.equals(merchant.getAuditStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "商家未通过审核，无法修改营业状态");
        }
        Shop shop = findShopByMerchant(id);
        if (shop == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该商家尚未创建店铺");
        }
        if (Shop.STATUS_OPEN.equals(businessStatus)
                && Shop.ADMIN_CONTROL_FORCE_CLOSED.equals(shop.getAdminControlStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "店铺已被强制关闭，请先解除强制关闭再开店");
        }
        if (businessStatus.equals(shop.getBusinessStatus())) {
            return buildView(merchant);
        }

        LambdaUpdateWrapper<Shop> update = new LambdaUpdateWrapper<Shop>()
                .eq(Shop::getId, shop.getId())
                .ne(Shop::getBusinessStatus, businessStatus)
                .set(Shop::getBusinessStatus, businessStatus);
        if (Shop.STATUS_OPEN.equals(businessStatus)) {
            update.and(w -> w.isNull(Shop::getAdminControlStatus)
                    .or().eq(Shop::getAdminControlStatus, Shop.ADMIN_CONTROL_NORMAL));
        }
        int rows = shopMapper.update(null, update);
        if (rows == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "店铺营业状态已变更，请刷新后重试");
        }

        logService.record(operatorId, AdminOperationLog.ACTION_SHOP_STATUS, AdminOperationLog.TARGET_MERCHANT, id,
                Shop.STATUS_OPEN.equals(businessStatus) ? "开店" : "打烊");
        return buildView(merchant);
    }

    /**
     * 管理员最高管控：强制关闭店铺（同时打烊并记录原因）/ 解除强制关闭。
     * 解除后店铺保持打烊，由商家自行决定是否重新开店。
     */
    @Transactional(rollbackFor = Exception.class)
    public MerchantView controlShop(Long id, String action, String reason, Long operatorId) {
        if (!"FORCE_CLOSE".equals(action) && !"RELEASE".equals(action)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "管控操作不合法");
        }
        Merchant merchant = merchantMapper.selectById(id);
        if (merchant == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        Shop shop = findShopByMerchant(id);
        if (shop == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该商家尚未创建店铺");
        }
        String finalReason = reason == null ? null : reason.trim();
        if ("FORCE_CLOSE".equals(action)) {
            if (!StringUtils.hasText(finalReason)) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "强制关闭必须填写原因");
            }
            int rows = shopMapper.update(null, new LambdaUpdateWrapper<Shop>()
                    .eq(Shop::getId, shop.getId())
                    .set(Shop::getBusinessStatus, Shop.STATUS_CLOSED)
                    .set(Shop::getAdminControlStatus, Shop.ADMIN_CONTROL_FORCE_CLOSED)
                    .set(Shop::getAdminControlReason, finalReason));
            if (rows == 0) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "店铺状态更新失败，请刷新后重试");
            }
            logService.record(operatorId, AdminOperationLog.ACTION_SHOP_CONTROL, AdminOperationLog.TARGET_SHOP,
                    shop.getId(), "强制关闭店铺：" + finalReason);
        } else {
            if (!Shop.ADMIN_CONTROL_FORCE_CLOSED.equals(shop.getAdminControlStatus())) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "店铺当前未被强制关闭");
            }
            int rows = shopMapper.update(null, new LambdaUpdateWrapper<Shop>()
                    .eq(Shop::getId, shop.getId())
                    .eq(Shop::getAdminControlStatus, Shop.ADMIN_CONTROL_FORCE_CLOSED)
                    .set(Shop::getAdminControlStatus, Shop.ADMIN_CONTROL_NORMAL)
                    .set(Shop::getAdminControlReason, null)
                    .set(Shop::getBusinessStatus, Shop.STATUS_CLOSED));
            if (rows == 0) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "店铺管控状态已变更，请刷新后重试");
            }
            logService.record(operatorId, AdminOperationLog.ACTION_SHOP_CONTROL, AdminOperationLog.TARGET_SHOP,
                    shop.getId(), "解除强制关闭（店铺保持打烊，由商家自行开店）");
        }
        return buildView(merchant);
    }

    private Set<Long> merchantIdsByShopName(String keyword) {
        List<Shop> shops = shopMapper.selectList(new LambdaQueryWrapper<Shop>()
                .select(Shop::getMerchantId)
                .like(Shop::getShopName, keyword));
        return shops.stream()
                .map(Shop::getMerchantId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private MerchantView buildView(Merchant merchant) {
        SysUser user = merchant.getUserId() == null ? null : userMapper.selectById(merchant.getUserId());
        return MerchantView.of(merchant, user, findShopByMerchant(merchant.getId()));
    }

    private Shop findShopByMerchant(Long merchantId) {
        List<Shop> shops = shopMapper.selectList(new LambdaQueryWrapper<Shop>()
                .eq(Shop::getMerchantId, merchantId)
                .orderByAsc(Shop::getId));
        return shops.isEmpty() ? null : shops.get(0);
    }

    /** 按页批量补齐账号与店铺信息，避免 N+1 查询 */
    private Page<MerchantView> toViewPage(Page<Merchant> source) {
        Page<MerchantView> result = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        List<Merchant> merchants = source.getRecords();
        if (merchants.isEmpty()) {
            result.setRecords(List.of());
            return result;
        }

        Set<Long> userIds = merchants.stream()
                .map(Merchant::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));
        Set<Long> merchantIds = merchants.stream()
                .map(Merchant::getId)
                .collect(Collectors.toSet());

        Map<Long, SysUser> userMap = userIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(SysUser::getId, Function.identity()));

        Map<Long, Shop> shopMap = shopMapper.selectList(new LambdaQueryWrapper<Shop>()
                        .in(Shop::getMerchantId, merchantIds)
                        .orderByAsc(Shop::getId))
                .stream()
                .collect(Collectors.toMap(Shop::getMerchantId, Function.identity(), (first, ignored) -> first));

        result.setRecords(merchants.stream()
                .map(merchant -> MerchantView.of(merchant,
                        userMap.get(merchant.getUserId()),
                        shopMap.get(merchant.getId())))
                .collect(Collectors.toList()));
        return result;
    }
}