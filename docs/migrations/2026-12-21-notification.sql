-- =============================================================================
-- 消息通知迁移脚本
-- 适用：MySQL 8.0+
-- 目标：
--   1. 新建 notification 表，记录学生端/商家端站内消息（新订单、订单状态、评价回复等）
-- 说明：脚本可重复执行（幂等）；不删除、不清空任何现有数据。
-- =============================================================================

CREATE TABLE IF NOT EXISTS notification (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT       NOT NULL COMMENT '接收用户（sys_user.id）',
    type        VARCHAR(40)  NOT NULL COMMENT '通知类型',
    title       VARCHAR(100) NOT NULL COMMENT '标题',
    content     VARCHAR(500) DEFAULT NULL COMMENT '内容',
    ref_type    VARCHAR(20)  DEFAULT NULL COMMENT '关联业务类型 order/review',
    ref_id      BIGINT       DEFAULT NULL COMMENT '关联业务 id',
    is_read     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已读 0 未读 1 已读',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_notification_user (user_id, is_read, create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '消息通知';