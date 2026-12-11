-- =============================================================================
-- 管理端（管理员端）迁移脚本
-- 仅执行一次；重复执行前请确认列/表不存在，避免 ALTER 报错。
-- 涉及三个模块：用户管理、商家管理（驳回原因）、操作日志。
-- =============================================================================

-- 1. 商家表：新增最近一次驳回原因
ALTER TABLE merchant
    ADD COLUMN reject_reason VARCHAR(200) DEFAULT NULL COMMENT '最近一次驳回原因' AFTER audit_status;

-- 2. 管理端操作日志表
CREATE TABLE IF NOT EXISTS admin_operation_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    operator_id BIGINT NOT NULL COMMENT '操作人 sys_user.id',
    action VARCHAR(50) NOT NULL COMMENT 'USER_STATUS/AUDIT_MERCHANT/SHOP_STATUS',
    target_type VARCHAR(20) NOT NULL COMMENT 'USER/MERCHANT',
    target_id BIGINT NOT NULL,
    detail VARCHAR(500) DEFAULT NULL COMMENT '操作详情，如 驳回：原因',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_operator_id (operator_id),
    KEY idx_action (action),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理端操作日志';