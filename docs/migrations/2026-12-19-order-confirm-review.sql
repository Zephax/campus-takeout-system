-- =============================================================================
-- 订单确认完成 + 基础评价（方案二：轻字段确认 + 菜品级评价）
-- 1. orders 增加 confirm_time：学生确认完成时间，为空表示未确认；订单状态机保持 6 状态不变。
-- 2. review 表已存在（order_id / user_id / product_id / shop_id / rating / content），无需结构变更。
-- 说明：脚本可重复执行（幂等）；不删除、不清空任何现有订单数据。
-- =============================================================================

SET @db_name = DATABASE();

-- orders.confirm_time
SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE orders ADD COLUMN confirm_time DATETIME DEFAULT NULL COMMENT ''用户确认完成时间'' AFTER finish_time',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'confirm_time'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;