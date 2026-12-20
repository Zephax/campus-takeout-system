-- =============================================================================
-- 商品图片升级迁移脚本
-- 1. product.image / order_item.product_image 由 VARCHAR(255) 升级为 LONGTEXT，
--    解决商家端上传 Base64 dataURL 时保存失败（Data too long for column 'image'）。
-- 2. 按菜品名称精确回填本地美食图片路径；没有对应素材的演示/模板菜品置空（NULL），
--    由前端展示默认占位图，不使用其他菜品图片代替。仅替换空值、旧占位图和旧的本地预设路径，
--    不覆盖商家自行上传的 Base64 / 外链图片。
-- 3. 同步回填订单明细快照中缺失或仍为旧预设路径的商品图片。
-- =============================================================================

ALTER TABLE product
    MODIFY COLUMN image LONGTEXT NULL COMMENT '图片地址（URL 或 Base64 dataURL）';

ALTER TABLE order_item
    MODIFY COLUMN product_image LONGTEXT NULL COMMENT '下单时商品图片快照（URL 或 Base64 dataURL）';

UPDATE product
SET image = CASE name
    WHEN '蛋炒饭' THEN '/images/products/staples/egg-fried-rice.webp'
    WHEN '牛肉面' THEN '/images/products/noodles/beef-noodles.webp'
    WHEN '青椒肉丝' THEN '/images/products/stir-fry/pepper-pork.webp'
    WHEN '番茄炒蛋' THEN '/images/products/stir-fry/tomato-eggs.webp'
    WHEN '柠檬水' THEN '/images/products/drinks/lemon-water.webp'
    WHEN '香菇滑鸡饭' THEN '/images/products/staples/shiitake-egg-rice.webp'
    WHEN '番茄牛肉面' THEN '/images/products/noodles/tomato-beef-noodles.webp'
    WHEN '老北京炸酱面' THEN '/images/products/noodles/beijing-fried-sauce-noodles.webp'
    WHEN '牛肉米粉' THEN '/images/products/noodles/beef-rice-noodles.webp'
    WHEN '麻婆豆腐' THEN '/images/products/stir-fry/mapo-tofu.webp'
    WHEN '宫保鸡丁' THEN '/images/products/stir-fry/kung-pao-chicken.webp'
    WHEN '清炒时蔬' THEN '/images/products/stir-fry/stir-fried-vegetables.webp'
    WHEN '糖醋里脊' THEN '/images/products/stir-fry/sweet-sour-pork.webp'
    WHEN '燕麦牛奶' THEN '/images/products/drinks/oat-milk.webp'
    WHEN '鲜榨橙汁' THEN '/images/products/drinks/orange-juice.webp'
    WHEN '皮蛋瘦肉粥' THEN '/images/products/staples/century-egg-pork-congee.webp'
    WHEN '番茄蛋花汤' THEN '/images/products/stir-fry/tomato-egg-drop-soup.webp'
    WHEN '鸡胸肉沙拉' THEN '/images/products/light-meals/chicken-breast-salad.webp'
    WHEN '牛油果藜麦沙拉' THEN '/images/products/light-meals/avocado-quinoa-salad.webp'
    WHEN '香辣鸡排' THEN '/images/products/snacks/chicken-cutlet.webp'
    WHEN '脆皮炸鸡块' THEN '/images/products/snacks/crispy-fried-chicken-bites.webp'
    WHEN '薯条' THEN '/images/products/snacks/fries.webp'
    WHEN '招牌麻辣香锅' THEN '/images/products/stir-fry/signature-spicy-hot-pot.webp'
    WHEN '番茄香锅' THEN '/images/products/stir-fry/tomato-hot-pot.webp'
    WHEN '鱼香肉丝盖浇饭' THEN '/images/products/staples/fish-fragrant-pork-rice.webp'
    WHEN '土豆牛肉盖浇饭' THEN '/images/products/staples/potato-beef-rice.webp'
    WHEN '午餐肉配菜' THEN '/images/products/stir-fry/luncheon-meat-side.webp'
    WHEN '藕片配菜' THEN '/images/products/stir-fry/lotus-root-side.webp'
    WHEN '冰镇酸梅汤' THEN '/images/products/drinks/iced-sour-plum-drink.webp'
    WHEN '鸡胸肉能量沙拉' THEN '/images/products/light-meals/chicken-energy-salad.webp'
    WHEN '牛油果虾仁沙拉' THEN '/images/products/light-meals/avocado-shrimp-salad.webp'
    WHEN '当季西瓜汁' THEN '/images/products/drinks/watermelon-juice.webp'
    WHEN '藜麦鸡胸碗' THEN '/images/products/light-meals/quinoa-chicken-bowl.webp'
    WHEN '全麦火腿三明治' THEN '/images/products/light-meals/whole-wheat-ham-sandwich.webp'
    WHEN '冰美式' THEN '/images/products/drinks/iced-americano.webp'
    WHEN '牛肉手工拉面' THEN '/images/products/noodles/beef-noodles.webp'
    WHEN '油泼扯面' THEN '/images/products/noodles/oil-splashed-noodles.webp'
    WHEN '滋补烩面' THEN '/images/products/noodles/hearty-braised-noodles.webp'
    WHEN '番茄鸡蛋盖浇面' THEN '/images/products/noodles/tomato-egg-noodle-rice.webp'
    WHEN '洋葱肉丝炒面' THEN '/images/products/noodles/onion-pork-stir-fried-noodles.webp'
    WHEN '重庆小面' THEN '/images/products/noodles/chongqing-noodles.webp'
    WHEN '酸辣粉' THEN '/images/products/noodles/hot-sour-glass-noodles.webp'
    WHEN '腊汁肉夹馍' THEN '/images/products/snacks/roujiamo.webp'
    WHEN '鱼香肉丝饭' THEN '/images/products/staples/fish-fragrant-pork-rice.webp'
    WHEN '番茄牛腩饭' THEN NULL
    WHEN '宫保鸡丁饭' THEN '/images/products/stir-fry/kung-pao-chicken.webp'
    WHEN '农家小炒肉盖饭' THEN NULL
    WHEN '干锅花菜' THEN NULL
    WHEN '紫菜蛋花汤' THEN NULL
    WHEN '玉米排骨汤' THEN NULL
    WHEN '山药炖鸡汤' THEN NULL
    WHEN '酸梅汤' THEN '/images/products/drinks/iced-sour-plum-drink.webp'
    WHEN '冰镇柠檬水' THEN '/images/products/drinks/lemon-water.webp'
    WHEN '兰州牛肉面' THEN '/images/products/noodles/beef-noodles.webp'
    WHEN '番茄鸡蛋面' THEN NULL
    WHEN '红烧牛肉面' THEN '/images/products/noodles/beef-noodles.webp'
    WHEN '阳春面' THEN NULL
    WHEN '炸酱面' THEN '/images/products/noodles/beijing-fried-sauce-noodles.webp'
    WHEN '红油拌面' THEN NULL
    WHEN '葱油拌面' THEN NULL
    WHEN '卤蛋' THEN NULL
    WHEN '香脆花生米' THEN NULL
    WHEN '原味豆浆' THEN NULL
    WHEN '酸梅汁' THEN '/images/products/drinks/iced-sour-plum-drink.webp'
    WHEN '麻辣香锅套餐' THEN '/images/products/stir-fry/signature-spicy-hot-pot.webp'
    WHEN '麻辣烫自选' THEN NULL
    WHEN '肥牛卷' THEN NULL
    WHEN '午餐肉' THEN '/images/products/stir-fry/luncheon-meat-side.webp'
    WHEN '嫩滑牛肉丸' THEN NULL
    WHEN '宽粉' THEN NULL
    WHEN '藕片' THEN '/images/products/stir-fry/lotus-root-side.webp'
    WHEN '土豆片' THEN NULL
    WHEN '香煎鸡胸沙拉' THEN '/images/products/light-meals/chicken-breast-salad.webp'
    WHEN '黑椒鸡胸沙拉' THEN '/images/products/light-meals/chicken-breast-salad.webp'
    WHEN '牛油果谷物碗' THEN '/images/products/light-meals/avocado-quinoa-salad.webp'
    WHEN '藜麦糙米饭杯' THEN NULL
    WHEN '杂粮牛肉碗' THEN NULL
    WHEN '无糖气泡水' THEN NULL
    WHEN '原味酸奶' THEN NULL
    WHEN '冷萃乌龙茶' THEN NULL
    WHEN '柠檬绿茶' THEN NULL
    WHEN '满杯百香果' THEN NULL
    WHEN '手打柠檬茶' THEN NULL
    WHEN '珍珠奶茶' THEN '/images/products/drinks/bubble-milk-tea.webp'
    WHEN '红豆奶茶' THEN NULL
    WHEN '四季春奶绿' THEN NULL
    WHEN '杨枝甘露' THEN NULL
    WHEN '双皮奶' THEN NULL
    WHEN '芋圆烧仙草' THEN NULL
    WHEN '椰奶西米露' THEN NULL
    WHEN '脆皮炸鸡排' THEN '/images/products/snacks/chicken-cutlet.webp'
    WHEN '香辣鸡米花' THEN '/images/products/snacks/popcorn-chicken.webp'
    WHEN '黄金薯条' THEN '/images/products/snacks/fries.webp'
    WHEN '烤肠' THEN NULL
    WHEN '蜜汁烤鸡翅' THEN '/images/products/snacks/chicken-wings.webp'
    WHEN '碳烤鱿鱼须' THEN NULL
    WHEN '章鱼小丸子' THEN NULL
    WHEN '香酥鸡柳' THEN NULL
    WHEN '冰可乐' THEN NULL
    WHEN '柠檬气泡水' THEN NULL
    WHEN '微辣香锅' THEN '/images/products/stir-fry/signature-spicy-hot-pot.webp'
    WHEN '中辣香锅' THEN '/images/products/stir-fry/signature-spicy-hot-pot.webp'
    WHEN '特辣香锅' THEN '/images/products/stir-fry/signature-spicy-hot-pot.webp'
    WHEN '牛油果沙拉' THEN '/images/products/light-meals/avocado-quinoa-salad.webp'
    WHEN '金枪鱼三明治' THEN NULL
    WHEN '燕麦拿铁' THEN NULL
    WHEN '凉拌面' THEN NULL
    WHEN '兰州拉面' THEN '/images/products/noodles/beef-noodles.webp'
    WHEN '一荤一素套餐' THEN NULL
    ELSE image
END
WHERE image IS NULL
   OR image = ''
   OR image LIKE '/images/products/%'
   OR image LIKE 'https://placehold.co/%';

UPDATE order_item oi
JOIN product p ON p.id = oi.product_id
SET oi.product_image = p.image
WHERE oi.product_image IS NULL
   OR oi.product_image = ''
   OR oi.product_image LIKE '/images/products/%'
   OR oi.product_image LIKE 'https://placehold.co/%';
