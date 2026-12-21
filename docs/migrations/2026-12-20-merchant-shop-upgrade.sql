-- =============================================================================
-- 商家端店铺管理与审核机制升级迁移脚本
-- 适用：MySQL 8.0+
-- 目标：
--   1. shop.logo 升级为 LONGTEXT（支持复用现有 Base64 dataURL 图片存储方式）
--   2. shop 新增管理员管控字段 admin_control_status / admin_control_reason
--   3. shop.merchant_id 增加唯一约束，数据库层兜底「一个商家一家店铺」
--   4. 新建 merchant_shop_change_request 店铺资料修改申请表，
--      并通过生成列 + 唯一索引兜底「同一店铺同时只允许一条待审核申请」
-- 说明：脚本可重复执行；不删除、不清空任何现有店铺/商家/菜品/订单数据。
-- =============================================================================

SET @db_name = DATABASE();

-- 1. shop.logo 升级为 LONGTEXT（MODIFY 本身幂等）
ALTER TABLE shop
    MODIFY COLUMN logo LONGTEXT NULL COMMENT '店铺 logo（URL / 本地路径 / Base64 dataURL）';

-- 2. shop.admin_control_status
SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE shop ADD COLUMN admin_control_status VARCHAR(20) NOT NULL DEFAULT ''NORMAL'' COMMENT ''管理员管控状态：NORMAL/FORCE_CLOSED'' AFTER business_status',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'shop' AND COLUMN_NAME = 'admin_control_status'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. shop.admin_control_reason
SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE shop ADD COLUMN admin_control_reason VARCHAR(255) DEFAULT NULL COMMENT ''管理员强制关闭原因'' AFTER admin_control_status',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'shop' AND COLUMN_NAME = 'admin_control_reason'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 4. shop.merchant_id 唯一索引（若存在重复店铺数据，此处会报错并中止，
--    请先人工确认数据归属后再执行，脚本不会自动删除任何店铺数据）
SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE shop ADD UNIQUE KEY uk_shop_merchant (merchant_id)',
        'SELECT 1'
    )
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'shop' AND INDEX_NAME = 'uk_shop_merchant'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 5. 店铺资料修改申请表
CREATE TABLE IF NOT EXISTS merchant_shop_change_request (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    merchant_id     BIGINT       NOT NULL COMMENT '商家 merchant.id',
    shop_id         BIGINT       NOT NULL COMMENT '店铺 shop.id',
    old_data        LONGTEXT     NULL COMMENT '提交时的店铺资料快照 JSON',
    new_data        LONGTEXT     NULL COMMENT '申请修改后的店铺资料 JSON',
    audit_status    VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '审核状态：PENDING/APPROVED/REJECTED',
    reject_reason   VARCHAR(500) DEFAULT NULL COMMENT '最近一次驳回原因',
    auditor_id      BIGINT       DEFAULT NULL COMMENT '审核人 sys_user.id',
    audit_time      DATETIME     DEFAULT NULL COMMENT '审核时间',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    pending_shop_id BIGINT GENERATED ALWAYS AS (CASE WHEN audit_status = 'PENDING' THEN shop_id ELSE NULL END) STORED COMMENT '仅待审核记录取 shop_id，用于唯一约束兜底单店单待审',
    PRIMARY KEY (id),
    KEY idx_mscr_merchant_id (merchant_id),
    KEY idx_mscr_shop_id (shop_id),
    KEY idx_mscr_audit_status (audit_status),
    KEY idx_mscr_create_time (create_time),
    UNIQUE KEY uk_mscr_pending_shop (pending_shop_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商家店铺资料修改申请';

-- 6. 兼容旧库：确保必要索引存在（字段/表已存在时安全跳过）
SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE merchant_shop_change_request ADD KEY idx_mscr_shop_id (shop_id)',
        'SELECT 1'
    )
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'merchant_shop_change_request' AND INDEX_NAME = 'idx_mscr_shop_id'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
