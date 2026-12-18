-- =============================================================================
-- 商家端订单管理字段迁移脚本
-- 需求：补全商家端订单管理模块（接单/拒单/开始制作/完成）。
-- 状态机：PENDING_PAYMENT -> PENDING_ACCEPT -> PREPARING -> COMPLETED；
--   PENDING_ACCEPT 可拒单（REJECTED）。「已接单」不是独立状态，用 accept_time 区分。
-- 为此 orders 表新增接单/制作/完成时间戳与拒单原因字段。
-- 仅执行一次；重复执行前请确认列不存在。
-- =============================================================================

ALTER TABLE orders
    ADD COLUMN accept_time   DATETIME      DEFAULT NULL COMMENT '接单时间' AFTER pay_time,
    ADD COLUMN prepare_time  DATETIME      DEFAULT NULL COMMENT '开始制作时间' AFTER accept_time,
    ADD COLUMN finish_time   DATETIME      DEFAULT NULL COMMENT '完成时间' AFTER prepare_time,
    ADD COLUMN reject_reason VARCHAR(255)  DEFAULT NULL COMMENT '拒单原因' AFTER finish_time;