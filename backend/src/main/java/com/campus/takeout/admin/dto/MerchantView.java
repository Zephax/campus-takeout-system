package com.campus.takeout.admin.dto;

import com.campus.takeout.merchant.entity.Merchant;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.user.entity.SysUser;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理端商家列表项：商家主体 + 关联账号 + 关联店铺的合并视图。
 */
@Data
public class MerchantView {

    /** merchant.id */
    private Long id;
    private Long userId;
    private String username;
    private String merchantName;
    private String contactPhone;
    /** PENDING / APPROVED / REJECTED */
    private String auditStatus;
    /** 最近一次驳回原因；通过后为 null */
    private String rejectReason;
    private Long shopId;
    private String shopName;
    /** OPEN / CLOSED；无店铺时为 null */
    private String businessStatus;
    /** NORMAL / FORCE_CLOSED；无店铺时为 null */
    private String adminControlStatus;
    private String adminControlReason;
    private LocalDateTime createTime;

    public static MerchantView of(Merchant merchant, SysUser user, Shop shop) {
        MerchantView view = new MerchantView();
        view.setId(merchant.getId());
        view.setUserId(merchant.getUserId());
        view.setUsername(user != null ? user.getUsername() : null);
        view.setMerchantName(merchant.getMerchantName());
        view.setContactPhone(merchant.getContactPhone());
        view.setAuditStatus(merchant.getAuditStatus());
        view.setRejectReason(merchant.getRejectReason());
        if (shop != null) {
            view.setShopId(shop.getId());
            view.setShopName(shop.getShopName());
            view.setBusinessStatus(shop.getBusinessStatus());
            view.setAdminControlStatus(shop.getAdminControlStatus());
            view.setAdminControlReason(shop.getAdminControlReason());
        }
        view.setCreateTime(merchant.getCreateTime());
        return view;
    }
}