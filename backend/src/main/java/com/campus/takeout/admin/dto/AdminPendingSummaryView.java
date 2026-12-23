package com.campus.takeout.admin.dto;

import lombok.Data;

/**
 * 管理端待审核任务汇总：三类审核队列各自的待处理数量与总数。
 */
@Data
public class AdminPendingSummaryView {

    /** 商家入驻待审核数 */
    private long merchantPending;
    /** 店铺资料修改待审核数 */
    private long shopChangePending;
    /** 店铺举报待审核数 */
    private long reportPending;
    /** 三类合计，用于菜单/铃铛红点 */
    private long total;
}
