package com.campus.takeout.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.takeout.admin.dto.AdminPendingSummaryView;
import com.campus.takeout.merchant.entity.Merchant;
import com.campus.takeout.merchant.entity.MerchantShopChangeRequest;
import com.campus.takeout.merchant.mapper.MerchantMapper;
import com.campus.takeout.merchant.mapper.MerchantShopChangeRequestMapper;
import com.campus.takeout.report.entity.ShopReport;
import com.campus.takeout.report.mapper.ShopReportMapper;
import org.springframework.stereotype.Service;

/**
 * 管理端待审核任务汇总：三类审核队列各自做一次 PENDING 计数。
 * <p>
 * 红点由业务状态实时推导，不依赖通知表，审核完成即自动消失。
 */
@Service
public class AdminPendingSummaryService {

    private final MerchantMapper merchantMapper;
    private final MerchantShopChangeRequestMapper changeRequestMapper;
    private final ShopReportMapper reportMapper;

    public AdminPendingSummaryService(MerchantMapper merchantMapper,
                                      MerchantShopChangeRequestMapper changeRequestMapper,
                                      ShopReportMapper reportMapper) {
        this.merchantMapper = merchantMapper;
        this.changeRequestMapper = changeRequestMapper;
        this.reportMapper = reportMapper;
    }

    public AdminPendingSummaryView summary() {
        long merchantPending = merchantMapper.selectCount(new LambdaQueryWrapper<Merchant>()
                .eq(Merchant::getAuditStatus, Merchant.AUDIT_PENDING));
        long shopChangePending = changeRequestMapper.selectCount(
                new LambdaQueryWrapper<MerchantShopChangeRequest>()
                        .eq(MerchantShopChangeRequest::getAuditStatus, MerchantShopChangeRequest.AUDIT_PENDING));
        long reportPending = reportMapper.selectCount(new LambdaQueryWrapper<ShopReport>()
                .eq(ShopReport::getStatus, ShopReport.STATUS_PENDING));

        AdminPendingSummaryView view = new AdminPendingSummaryView();
        view.setMerchantPending(merchantPending);
        view.setShopChangePending(shopChangePending);
        view.setReportPending(reportPending);
        view.setTotal(merchantPending + shopChangePending + reportPending);
        return view;
    }
}
