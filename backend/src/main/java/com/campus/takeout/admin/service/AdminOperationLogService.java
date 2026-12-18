package com.campus.takeout.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.admin.entity.AdminOperationLog;
import com.campus.takeout.admin.mapper.AdminOperationLogMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 管理端操作日志：记录 + 分页查询。
 * <p>
 * 写入用 try/catch 包住，失败仅告警，不阻断主业务——保证迁移脚本未执行（表不存在）时，
 * 用户管理 / 商家审核等主流程仍然可用。
 */
@Service
public class AdminOperationLogService {

    /** 单页上限，防止前端传 size=999999 拖垮数据库 */
    private static final long MAX_PAGE_SIZE = 50;

    private static final Logger log = LoggerFactory.getLogger(AdminOperationLogService.class);

    private final AdminOperationLogMapper logMapper;

    public AdminOperationLogService(AdminOperationLogMapper logMapper) {
        this.logMapper = logMapper;
    }

    /**
     * 记录一条操作日志。任何异常仅记 warn，不向上抛。
     */
    public void record(Long operatorId, String action, String targetType, Long targetId, String detail) {
        try {
            AdminOperationLog entry = new AdminOperationLog();
            entry.setOperatorId(operatorId);
            entry.setAction(action);
            entry.setTargetType(targetType);
            entry.setTargetId(targetId);
            entry.setDetail(detail);
            logMapper.insert(entry);
        } catch (Exception e) {
            log.warn("管理端操作日志写入失败：action={}, target={}#{}", action, targetType, targetId, e);
        }
    }

    /**
     * 分页查询操作日志，支持按动作过滤，按 id 倒序。
     */
    public Page<AdminOperationLog> page(String action, long page, long size) {
        long current = page < 1 ? 1 : page;
        long pageSize = size < 1 ? 10 : Math.min(size, MAX_PAGE_SIZE);

        LambdaQueryWrapper<AdminOperationLog> wrapper = new LambdaQueryWrapper<AdminOperationLog>()
                .eq(StringUtils.hasText(action), AdminOperationLog::getAction, action)
                .orderByDesc(AdminOperationLog::getId);

        return logMapper.selectPage(new Page<>(current, pageSize), wrapper);
    }
}