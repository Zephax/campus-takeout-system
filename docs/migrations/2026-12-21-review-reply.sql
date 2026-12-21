-- =============================================================================
-- 评价回复迁移脚本
-- 适用：MySQL 8.0+
-- 目标：
--   1. review 表新增 reply（商家回复内容）
--   2. review 表新增 reply_time（商家回复时间，为空表示未回复）
-- 说明：脚本可重复执行（幂等）；不删除、不清空任何现有评价数据。
-- =============================================================================

SET @db_name = DATABASE();

-- 1. review.reply
SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE review ADD COLUMN reply VARCHAR(500) DEFAULT NULL COMMENT ''商家回复内容'' AFTER content',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'review' AND COLUMN_NAME = 'reply'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. review.reply_time
SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE review ADD COLUMN reply_time DATETIME DEFAULT NULL COMMENT ''商家回复时间'' AFTER reply',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'review' AND COLUMN_NAME = 'reply_time'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;