/**
 * 菜品分类展示映射（学生端聚合展示用）。
 *
 * 后端菜品接口只返回 categoryId，不返回分类名称；前端没有公开的分类接口，
 * 因此按 docs/database.sql 与种子数据的分类顺序建立 id -> 名称映射作为兜底。
 * 若接口返回了 categoryName（演示数据），优先使用接口字段。
 */
export const CATEGORY_NAME_MAP = {
  1: '主食',
  2: '小炒',
  3: '饮品',
  4: '汤粥',
  5: '沙拉轻食',
  6: '小吃炸物',
  7: '招牌香锅',
  8: '盖浇饭',
  9: '香锅配菜',
  10: '饮品小吃',
  11: '低脂沙拉',
  12: '鲜榨果汁',
  13: '谷物轻食',
  14: '咖啡茶饮',
  15: '手工面',
  16: '盖浇面',
  17: '陕味小面',
  18: '特色小吃'
}

export const CATEGORY_ICONS = {
  主食: '🍚',
  小炒: '🥘',
  饮品: '🥤',
  汤粥: '🥣',
  沙拉轻食: '🥗',
  小吃炸物: '🍟',
  招牌香锅: '🍲',
  盖浇饭: '🍛',
  香锅配菜: '🥬',
  饮品小吃: '🧋',
  低脂沙拉: '🥗',
  鲜榨果汁: '🧃',
  谷物轻食: '🥣',
  咖啡茶饮: '☕',
  手工面: '🍜',
  盖浇面: '🍝',
  陕味小面: '🌶️',
  特色小吃: '🥟',
  香锅: '🍲',
  小吃: '🍟',
  沙拉: '🥗',
  三明治: '🥪',
  面食: '🍜',
  套餐: '🍱'
}

export function categoryNameOf(product) {
  if (!product) return '其他'
  return product.categoryName || CATEGORY_NAME_MAP[product.categoryId] || '其他'
}

export function categoryIconOf(name) {
  return CATEGORY_ICONS[name] || '🍽️'
}
