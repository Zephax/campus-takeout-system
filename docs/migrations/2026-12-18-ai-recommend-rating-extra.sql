-- =============================================================================
-- 跨店铺推荐：为新增演示店铺补评分
-- 需求：AI 推荐跨店排序时，新店菜品也应有评分数据参与加权，制造跨店评分差异。
-- 用「店铺 id + 菜品名」子查询定位 product_id，避免硬编码主键。
-- 仅执行一次；重复执行会导致 reviewCount 翻倍。
-- =============================================================================

-- 川香麻辣香锅（shop_id=2）
INSERT INTO review (order_id, user_id, product_id, shop_id, rating, content)
SELECT 2001, 2, id, shop_id, 5, '麻辣够味，下饭神器' FROM product WHERE shop_id = 2 AND name = '招牌麻辣香锅';
INSERT INTO review (order_id, user_id, product_id, shop_id, rating, content)
SELECT 2002, 2, id, shop_id, 5, '每次必点' FROM product WHERE shop_id = 2 AND name = '招牌麻辣香锅';
INSERT INTO review (order_id, user_id, product_id, shop_id, rating, content)
SELECT 2003, 2, id, shop_id, 4, '略油，整体不错' FROM product WHERE shop_id = 2 AND name = '招牌麻辣香锅';
INSERT INTO review (order_id, user_id, product_id, shop_id, rating, content)
SELECT 2004, 2, id, shop_id, 4, '酸甜开胃' FROM product WHERE shop_id = 2 AND name = '番茄香锅';
INSERT INTO review (order_id, user_id, product_id, shop_id, rating, content)
SELECT 2005, 2, id, shop_id, 4, '不吃辣也能吃' FROM product WHERE shop_id = 2 AND name = '番茄香锅';
INSERT INTO review (order_id, user_id, product_id, shop_id, rating, content)
SELECT 2006, 2, id, shop_id, 4, '下饭实惠' FROM product WHERE shop_id = 2 AND name = '鱼香肉丝盖浇饭';
INSERT INTO review (order_id, user_id, product_id, shop_id, rating, content)
SELECT 2007, 2, id, shop_id, 4, '量挺大' FROM product WHERE shop_id = 2 AND name = '鱼香肉丝盖浇饭';

-- 老陕面馆·手工面（shop_id=4）
INSERT INTO review (order_id, user_id, product_id, shop_id, rating, content)
SELECT 2008, 2, id, shop_id, 5, '面条筋道，牛肉大块' FROM product WHERE shop_id = 4 AND name = '牛肉手工拉面';
INSERT INTO review (order_id, user_id, product_id, shop_id, rating, content)
SELECT 2009, 2, id, shop_id, 5, '手工面就是香' FROM product WHERE shop_id = 4 AND name = '牛肉手工拉面';
INSERT INTO review (order_id, user_id, product_id, shop_id, rating, content)
SELECT 2010, 2, id, shop_id, 4, '汤底不错' FROM product WHERE shop_id = 4 AND name = '牛肉手工拉面';
INSERT INTO review (order_id, user_id, product_id, shop_id, rating, content)
SELECT 2011, 2, id, shop_id, 5, '油泼辣子香而不燥' FROM product WHERE shop_id = 4 AND name = '油泼扯面';
INSERT INTO review (order_id, user_id, product_id, shop_id, rating, content)
SELECT 2012, 2, id, shop_id, 4, '面宽有嚼劲' FROM product WHERE shop_id = 4 AND name = '油泼扯面';
INSERT INTO review (order_id, user_id, product_id, shop_id, rating, content)
SELECT 2013, 2, id, shop_id, 5, '地道小面' FROM product WHERE shop_id = 4 AND name = '重庆小面';
INSERT INTO review (order_id, user_id, product_id, shop_id, rating, content)
SELECT 2014, 2, id, shop_id, 4, '麻辣鲜香' FROM product WHERE shop_id = 4 AND name = '重庆小面';
INSERT INTO review (order_id, user_id, product_id, shop_id, rating, content)
SELECT 2015, 2, id, shop_id, 4, '馍酥肉香' FROM product WHERE shop_id = 4 AND name = '腊汁肉夹馍';
