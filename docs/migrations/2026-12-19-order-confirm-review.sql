-- =============================================================================
-- 订单确认完成 + 基础评价（方案二：轻字段确认 + 菜品级评价）
-- 1. orders 增加 confirm_time：学生确认完成时间，为空表示未确认；订单状态机保持 6 状态不变。
-- 2. review 表已存在（order_id / user_id / product_id / shop_id / rating / content），无需结构变更。
-- 仅执行一次；重复执行请先确认 confirm_time 列不存在，避免 ALTER 报错。
-- =============================================================================

ALTER TABLE orders
    ADD COLUMN confirm_time DATETIME DEFAULT NULL COMMENT '用户确认完成时间' AFTER finish_time;
