-- ============================================================
-- P10 校园外卖点餐系统 - 数据库初始化脚本
-- 适用：MySQL 8.0+
-- 字符集：utf8mb4
-- 说明：第一版约 10 张核心表，另含 2 张可选表（AI 对话日志、评价）
--       金额统一 DECIMAL(10,2)，数量/库存统一 INT，状态使用字符串枚举
-- ============================================================

CREATE DATABASE IF NOT EXISTS campus_takeout
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;

USE campus_takeout;

-- ------------------------------------------------------------
-- 1. 用户表（学生 / 商家 / 管理员统一存放）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_user (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  username    VARCHAR(50) NOT NULL COMMENT '登录账号',
  password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密密码',
  nickname    VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
  phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  role        VARCHAR(20) NOT NULL DEFAULT 'STUDENT' COMMENT '角色：STUDENT/MERCHANT/ADMIN',
  status      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ------------------------------------------------------------
-- 2. 商家主体
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS merchant (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id       BIGINT       NOT NULL COMMENT '关联 sys_user.id',
  merchant_name VARCHAR(100) NOT NULL COMMENT '商家名称',
  contact_phone VARCHAR(20)   DEFAULT NULL COMMENT '联系电话',
  audit_status  VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '审核状态：PENDING/APPROVED/REJECTED',
  reject_reason VARCHAR(200)  DEFAULT NULL COMMENT '最近一次驳回原因；REJECTED 时必填，通过审核时置空',
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商家主体';

-- ------------------------------------------------------------
-- 3. 店铺
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS shop (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  merchant_id      BIGINT       NOT NULL COMMENT '关联 merchant.id',
  shop_name        VARCHAR(100) NOT NULL COMMENT '店铺名称',
  description      VARCHAR(500)  DEFAULT NULL COMMENT '店铺简介',
  logo             LONGTEXT     NULL COMMENT '店铺 logo（URL / 本地路径 / Base64 dataURL）',
  address          VARCHAR(255)  DEFAULT NULL COMMENT '店铺地址',
  business_status  VARCHAR(20)  NOT NULL DEFAULT 'OPEN' COMMENT '营业状态：OPEN/CLOSED',
  admin_control_status VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '管理员管控状态：NORMAL/FORCE_CLOSED',
  admin_control_reason VARCHAR(255) DEFAULT NULL COMMENT '管理员强制关闭原因',
  delivery_enabled TINYINT      NOT NULL DEFAULT 1 COMMENT '是否支持商家配送：1是 0否',
  pickup_enabled   TINYINT      NOT NULL DEFAULT 1 COMMENT '是否支持到店自取：1是 0否',
  delivery_fee     DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '配送费',
  create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_shop_merchant (merchant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='店铺';

-- ------------------------------------------------------------
-- 4. 菜品分类
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS category (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  shop_id     BIGINT      NOT NULL COMMENT '关联 shop.id',
  name        VARCHAR(50) NOT NULL COMMENT '分类名称',
  sort        INT         NOT NULL DEFAULT 0 COMMENT '排序值',
  status      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_shop_id (shop_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜品分类';

-- ------------------------------------------------------------
-- 5. 菜品
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS product (
  id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  shop_id     BIGINT        NOT NULL COMMENT '关联 shop.id',
  category_id BIGINT         DEFAULT NULL COMMENT '关联 category.id',
  name        VARCHAR(100)  NOT NULL COMMENT '菜品名称',
  description VARCHAR(500)   DEFAULT NULL COMMENT '菜品介绍',
  image       LONGTEXT     NULL COMMENT '图片地址（URL 或 Base64 dataURL）',
  spicy_level TINYINT        NOT NULL DEFAULT 0 COMMENT '辣度：0不辣 1微辣 2中辣 3超辣',
  price       DECIMAL(10,2) NOT NULL COMMENT '价格',
  stock       INT           NOT NULL DEFAULT 0 COMMENT '库存',
  sales       INT           NOT NULL DEFAULT 0 COMMENT '累计销量',
  status      TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：1上架 0下架',
  create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_shop_id (shop_id),
  KEY idx_category_id (category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜品';

-- ------------------------------------------------------------
-- 6. 购物车（一个用户 + 一个店铺 对应一个购物车）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cart (
  id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id     BIGINT   NOT NULL COMMENT '关联 sys_user.id',
  shop_id     BIGINT   NOT NULL COMMENT '关联 shop.id',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_shop (user_id, shop_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车';

-- ------------------------------------------------------------
-- 7. 购物车商品明细
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cart_item (
  id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
  cart_id     BIGINT   NOT NULL COMMENT '关联 cart.id',
  product_id  BIGINT   NOT NULL COMMENT '关联 product.id',
  quantity    INT      NOT NULL DEFAULT 1 COMMENT '数量',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_cart_id (cart_id),
  KEY idx_product_id (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车商品明细';

-- ------------------------------------------------------------
-- 8. 订单主表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS orders (
  id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  order_no      VARCHAR(32)   NOT NULL COMMENT '订单号（分类字母+当日序号，如 A12）',
  order_date    DATE          NOT NULL COMMENT '下单日期，订单号序号按天清零',
  user_id       BIGINT        NOT NULL COMMENT '下单用户',
  shop_id       BIGINT        NOT NULL COMMENT '所属店铺',
  total_amount  DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '商品总额',
  delivery_fee  DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '配送费',
  pay_amount    DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '实付金额',
  delivery_type VARCHAR(20)   NOT NULL DEFAULT 'DELIVERY' COMMENT '配送方式：DELIVERY/PICKUP',
  address       VARCHAR(255)   DEFAULT NULL COMMENT '配送地址',
  remark        VARCHAR(255)   DEFAULT NULL COMMENT '备注',
  order_status  VARCHAR(30)   NOT NULL DEFAULT 'PENDING_PAYMENT' COMMENT '订单状态',
  pay_status    VARCHAR(20)   NOT NULL DEFAULT 'UNPAID' COMMENT '支付状态：UNPAID/PAID',
  create_time   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  pay_time      DATETIME       DEFAULT NULL COMMENT '支付时间',
  accept_time   DATETIME       DEFAULT NULL COMMENT '接单时间',
  prepare_time  DATETIME       DEFAULT NULL COMMENT '开始制作时间',
  finish_time   DATETIME       DEFAULT NULL COMMENT '完成时间',
  confirm_time  DATETIME       DEFAULT NULL COMMENT '用户确认完成时间，空表示未确认',
  reject_reason VARCHAR(255)   DEFAULT NULL COMMENT '拒单原因',
  update_time   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_date_no (order_date, order_no),
  KEY idx_user_id (user_id),
  KEY idx_shop_id (shop_id),
  KEY idx_order_status (order_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单主表';

-- ------------------------------------------------------------
-- 9. 订单商品明细（下单时快照）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS order_item (
  id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  order_id      BIGINT        NOT NULL COMMENT '关联 orders.id',
  product_id    BIGINT        NOT NULL COMMENT '关联 product.id',
  product_name  VARCHAR(100)  NOT NULL COMMENT '下单时商品名称快照',
  product_image LONGTEXT     NULL COMMENT '下单时商品图片快照（URL 或 Base64 dataURL）',
  price         DECIMAL(10,2) NOT NULL COMMENT '下单时单价快照',
  quantity      INT           NOT NULL COMMENT '数量',
  subtotal      DECIMAL(10,2) NOT NULL COMMENT '小计',
  create_time   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_order_id (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单商品明细';

-- ------------------------------------------------------------
-- 10. 模拟支付记录
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS payment (
  id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  order_id       BIGINT        NOT NULL COMMENT '关联 orders.id',
  payment_no     VARCHAR(32)   NOT NULL COMMENT '支付流水号（唯一）',
  amount         DECIMAL(10,2) NOT NULL COMMENT '支付金额',
  payment_method VARCHAR(20)   NOT NULL DEFAULT 'MOCK' COMMENT '支付方式：MOCK',
  payment_status VARCHAR(20)   NOT NULL DEFAULT 'SUCCESS' COMMENT '支付状态：SUCCESS/FAILED',
  pay_time       DATETIME       DEFAULT NULL COMMENT '支付时间',
  create_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_payment_no (payment_no),
  KEY idx_order_id (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='模拟支付记录';

-- ------------------------------------------------------------
-- 11.（可选）AI 对话日志
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ai_chat_log (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id     BIGINT      NOT NULL COMMENT '用户',
  session_id  VARCHAR(64) NOT NULL COMMENT '会话标识',
  role        VARCHAR(20) NOT NULL COMMENT 'user/assistant',
  content     TEXT        NOT NULL COMMENT '对话内容',
  meta        TEXT        NULL     COMMENT '助手消息附加数据 JSON（products/clarify）',
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_user_session (user_id, session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 对话日志（可选）';

-- ------------------------------------------------------------
-- 12.（可选）订单评价
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS review (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  order_id    BIGINT       NOT NULL COMMENT '关联 orders.id',
  user_id     BIGINT       NOT NULL COMMENT '评价用户',
  product_id  BIGINT       NULL     COMMENT '评价菜品（可选，AI 推荐聚合用）',
  shop_id     BIGINT       NOT NULL COMMENT '店铺',
  rating      TINYINT      NOT NULL DEFAULT 5 COMMENT '评分 1-5',
  content     VARCHAR(500)  DEFAULT NULL COMMENT '评价内容',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_order_id (order_id),
  KEY idx_shop_id (shop_id),
  KEY idx_product_id (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单评价（可选）';

-- ------------------------------------------------------------
-- 13. 商家店铺资料修改申请
-- ------------------------------------------------------------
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

-- ============================================================
-- 演示数据（可选）
-- 说明：password 列使用 "123456" 的 BCrypt 示例值。
--       如登录失败，请调用 POST /api/auth/register 重新生成账号。
-- ============================================================
INSERT INTO sys_user (username, password, nickname, phone, role, status) VALUES
  ('admin',    '$2a$10$5dOEKn8KQUMTATg88K6QKeby4HAtMc0Ad9YrXtNoLNS9dr9mlLfpu', '平台管理员', '13800000000', 'ADMIN',    1),
  ('student1', '$2a$10$5dOEKn8KQUMTATg88K6QKeby4HAtMc0Ad9YrXtNoLNS9dr9mlLfpu', '张三',       '13800000001', 'STUDENT',  1),
  ('merchant1','$2a$10$5dOEKn8KQUMTATg88K6QKeby4HAtMc0Ad9YrXtNoLNS9dr9mlLfpu', '李老板',     '13800000002', 'MERCHANT', 1);

INSERT INTO merchant (user_id, merchant_name, contact_phone, audit_status) VALUES
  (3, '校园美食商家', '13800000002', 'APPROVED');

INSERT INTO shop (merchant_id, shop_name, description, address, business_status, delivery_enabled, pickup_enabled, delivery_fee) VALUES
  (1, '一食堂·家常菜', '校园周边家常小炒，实惠美味', '一食堂 2 楼 201', 'OPEN', 1, 1, 3.00);

INSERT INTO category (shop_id, name, sort, status) VALUES
  (1, '主食',     1, 1),
  (1, '小炒',     2, 1),
  (1, '饮品',     3, 1),
  (1, '汤粥',     4, 1),
  (1, '沙拉轻食', 5, 1),
  (1, '小吃炸物', 6, 1);

INSERT INTO product (shop_id, category_id, name, description, image, spicy_level, price, stock, sales, status) VALUES
  (1, 1, '蛋炒饭',       '粒粒分明，鸡蛋香浓郁',       '/images/products/staples/egg-fried-rice.webp',    0, 12.00, 100, 0, 1),
  (1, 1, '牛肉面',       '大块牛肉，汤浓味美',         '/images/products/noodles/beef-noodles.webp',      1, 15.00, 80,  0, 1),
  (1, 2, '青椒肉丝',     '家常下饭小炒',               '/images/products/stir-fry/pepper-pork.webp',      1, 16.00, 60,  0, 1),
  (1, 2, '番茄炒蛋',     '酸甜可口，老少皆宜',         '/images/products/stir-fry/tomato-eggs.webp',      0, 13.00, 70,  0, 1),
  (1, 3, '柠檬水',       '清爽解腻',                   '/images/products/drinks/lemon-water.webp',        0, 5.00,  200, 0, 1);

-- AI 演示数据：覆盖意图解析的口味/品类词（饭/面/粉/汤粥/沙拉/炸物、清淡/酸甜/香辣/软糯/酥脆），
-- sales 非 0 便于推荐排序；仅新增，不改动上方既有数据。
INSERT INTO product (shop_id, category_id, name, description, image, spicy_level, price, stock, sales, status) VALUES
  -- 主食
  (1, 1, '香菇滑鸡饭',     '香菇滑鸡，米饭松软，咸鲜入味',        '/images/products/staples/shiitake-egg-rice.webp',    0, 14.00, 90,  320, 1),
  (1, 1, '番茄牛肉面',     '番茄汤底，牛肉软烂，酸香开胃',        '/images/products/noodles/tomato-beef-noodles.webp',  0, 16.00, 70,  260, 1),
  (1, 1, '老北京炸酱面',   '酱香浓郁，面条劲道，咸香适口',        '/images/products/noodles/beijing-fried-sauce-noodles.webp', 0, 13.00, 80,  180, 1),
  (1, 1, '牛肉米粉',       '汤浓粉滑，牛肉软烂，咸鲜暖胃',        '/images/products/noodles/beef-rice-noodles.webp',    1, 14.00, 85,  230, 1),
  -- 小炒
  (1, 2, '麻婆豆腐',       '麻辣鲜香，豆腐软嫩，下饭神器',        '/images/products/stir-fry/mapo-tofu.webp',           3, 12.00, 100, 400, 1),
  (1, 2, '宫保鸡丁',       '酸甜微辣，花生香脆，鸡肉滑嫩',        '/images/products/stir-fry/kung-pao-chicken.webp',    1, 18.00, 60,  350, 1),
  (1, 2, '清炒时蔬',       '清淡少油，时令青菜，健康低脂',        '/images/products/stir-fry/stir-fried-vegetables.webp', 0, 9.00,  120, 210, 1),
  (1, 2, '糖醋里脊',       '外皮酥脆，酸甜可口，肉质软嫩',        '/images/products/stir-fry/sweet-sour-pork.webp',     0, 22.00, 50,  300, 1),
  -- 饮品
  (1, 3, '燕麦牛奶',       '燕麦醇香，口感丝滑，健康轻负担',      '/images/products/drinks/oat-milk.webp',             0, 8.00,  150, 150, 1),
  (1, 3, '鲜榨橙汁',       '现榨橙汁，酸甜清爽，维C满满',         '/images/products/drinks/orange-juice.webp',          0, 10.00, 140, 140, 1),
  -- 汤粥
  (1, 4, '皮蛋瘦肉粥',     '绵密软糯，咸鲜适口，暖胃养人',        '/images/products/staples/century-egg-pork-congee.webp', 0, 7.00,  160, 260, 1),
  (1, 4, '番茄蛋花汤',     '酸甜开胃，蛋花滑嫩，清淡爽口',        '/images/products/stir-fry/tomato-egg-drop-soup.webp', 0, 6.00,  180, 190, 1),
  -- 沙拉轻食
  (1, 5, '鸡胸肉沙拉',     '低脂鸡胸，新鲜蔬菜，减脂轻食',        '/images/products/light-meals/chicken-breast-salad.webp', 0, 16.00, 60,  170, 1),
  (1, 5, '牛油果藜麦沙拉', '牛油果绵软，藜麦饱腹，健康轻食',      '/images/products/light-meals/avocado-quinoa-salad.webp', 0, 19.00, 40,  90,  1),
  -- 小吃炸物
  (1, 6, '香辣鸡排',       '外皮酥脆，香辣过瘾，现炸现卖',        '/images/products/snacks/chicken-cutlet.webp',        2, 12.00, 90,  380, 1),
  (1, 6, '脆皮炸鸡块',     '金黄酥脆，外酥里嫩，趁热最香',        '/images/products/snacks/crispy-fried-chicken-bites.webp', 0, 15.00, 80,  320, 1),
  (1, 6, '薯条',           '外脆内软，咸香可口，现炸现卖',        '/images/products/snacks/fries.webp',                 0, 8.00,  200, 200, 1);

-- ============================================================
-- 版本升级脚本（V1 → V1.1：菜品新增辣度）
-- 说明：老库已建有 product 表时，按需手动执行下方语句即可，
--       直接跑本文件新建的表已包含 spicy_level，无需重复执行。
-- ============================================================
-- ALTER TABLE product
--   ADD COLUMN spicy_level TINYINT NOT NULL DEFAULT 0 COMMENT '辣度：0不辣 1微辣 2中辣 3超辣' AFTER image;

-- ============================================================
-- 版本升级脚本（V1 → V1.2：商家表补充驳回原因）
-- 说明：老库已建有 merchant 表时，按需手动执行下方语句即可，
--       直接跑本文件新建的表已包含 reject_reason，无需重复执行。
-- ============================================================
-- ALTER TABLE merchant
--   ADD COLUMN reject_reason VARCHAR(200) DEFAULT NULL COMMENT '最近一次驳回原因；REJECTED 时必填，通过审核时置空'
--   AFTER audit_status;

-- ============================================================
-- 版本升级脚本（V1 → V1.3：商品图片支持 Base64 与本地图片路径）
-- 说明：老库 product.image / order_item.product_image 为 VARCHAR(255)，
--       无法保存商家端压缩后的 Base64 dataURL。请执行 docs/migrations/2026-12-20-product-images.sql
--       完成列类型升级与演示菜品图片路径回填。
-- ============================================================
-- ALTER TABLE product
--   MODIFY COLUMN image LONGTEXT NULL COMMENT '图片地址（URL 或 Base64 dataURL）';
-- ALTER TABLE order_item
--   MODIFY COLUMN product_image LONGTEXT NULL COMMENT '下单时商品图片快照（URL 或 Base64 dataURL）';
