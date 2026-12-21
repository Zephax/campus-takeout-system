-- =============================================================================
-- 评价图片迁移脚本
-- 适用：MySQL 8.0+
-- 目标：
--   1. review 表新增 images（评价图片，JSON 数组，每项为压缩后的 dataURL）
-- 说明：脚本可重复执行（幂等）；不删除、不清空任何现有评价数据。
-- =============================================================================

SET @db_name = DATABASE();

-- review.images
SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE review ADD COLUMN images LONGTEXT DEFAULT NULL COMMENT ''评价图片（JSON 数组 dataURL）'' AFTER content',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'review' AND COLUMN_NAME = 'images'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;