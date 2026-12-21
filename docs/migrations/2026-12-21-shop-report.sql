-- 店铺举报迁移脚本（幂等可重复执行）
-- 说明：
--   1. 新建 shop_report 表，记录学生对店铺的举报（含图片，dataURL 压缩后以 JSON 数组存 TEXT）；
--   2. 举报提交后进入 PENDING，管理员端审核后置为 HANDLED（举报成立）/ DISMISSED（驳回）；
--   3. 图片沿用评价图片的存储方式（JSON 数组 + dataURL），无需独立文件服务。
CREATE TABLE IF NOT EXISTS shop_report (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    shop_id     BIGINT       NOT NULL COMMENT '被举报店铺 shop.id',
    reporter_id BIGINT       NOT NULL COMMENT '举报人 sys_user.id',
    type        VARCHAR(40)  NOT NULL COMMENT '举报类型：FOOD_SAFETY/QUALITY/HYGIENE/SERVICE/OTHER',
    reason      VARCHAR(500) NOT NULL COMMENT '举报原因描述',
    images      TEXT         NULL COMMENT '举报图片（JSON 数组，压缩后 dataURL）',
    status      VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '审核状态：PENDING/HANDLED/DISMISSED',
    handler_id  BIGINT       NULL COMMENT '处理人 sys_user.id（管理员）',
    handle_note VARCHAR(200) NULL COMMENT '处理说明',
    handle_time DATETIME     NULL COMMENT '处理时间',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '举报时间',
    PRIMARY KEY (id),
    KEY idx_report_shop (shop_id),
    KEY idx_report_status (status, create_time),
    KEY idx_report_reporter (reporter_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '店铺举报';