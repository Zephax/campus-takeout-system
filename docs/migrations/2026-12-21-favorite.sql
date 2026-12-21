-- =============================================================================
-- 学生端收藏功能迁移脚本（店铺 + 菜品）
-- 适用：MySQL 8.0+
-- 目标：
--   1. 新建 favorite 表，支持学生收藏店铺与菜品
--   2. user_id + target_type + target_id 唯一约束，数据库层兜底「同一目标不重复收藏」
--   3. target_type 取值 SHOP / PRODUCT，target_id 对应 shop.id / product.id
-- 说明：脚本可重复执行；不删除、不清空任何现有数据。
-- =============================================================================

CREATE TABLE IF NOT EXISTS favorite (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT      NOT NULL COMMENT '关联 sys_user.id',
    target_type VARCHAR(20) NOT NULL COMMENT '收藏目标类型：SHOP/PRODUCT',
    target_id   BIGINT      NOT NULL COMMENT '收藏目标 id（店铺 shop.id / 菜品 product.id）',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
    update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_target (user_id, target_type, target_id),
    KEY idx_user_id (user_id),
    KEY idx_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生收藏（店铺/菜品）';