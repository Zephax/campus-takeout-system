-- =============================================================================
-- 订单号规则改造迁移脚本
-- 需求：订单号由「ORD+时间戳+随机数」改为「分类字母+当日序号」（如 A12、B45）。
--   - 字母 = 首个菜品的分类（主食A 小炒B 饮品C 汤粥D 沙拉轻食E 小吃炸物F）
--   - 数字 = 该分类当日第几单，按天清零
-- 为支持跨天重复使用同一订单号，orders 表新增 order_date，唯一键改为 (order_date, order_no)。
-- 仅执行一次；重复执行前请确认列/键不存在。
-- =============================================================================

-- 1. 新增下单日期列（兼容已有数据：先按 create_time 回填再置为 NOT NULL）
ALTER TABLE orders
    ADD COLUMN order_date DATE DEFAULT NULL COMMENT '下单日期，订单号序号按天清零' AFTER order_no;

UPDATE orders
SET order_date = DATE(create_time)
WHERE order_date IS NULL;

ALTER TABLE orders
    MODIFY COLUMN order_date DATE NOT NULL COMMENT '下单日期，订单号序号按天清零';

-- 2. 唯一键：订单号按天唯一（跨天可复用同一序号）
ALTER TABLE orders
    DROP INDEX uk_order_no,
    ADD UNIQUE KEY uk_order_date_no (order_date, order_no);