/**
 * 站点级常量：站名收敛为单一改名点。
 *
 * 修改 SITE_NAME 即可让 Logo、浏览器标题、登录/注册页标题等全站同步改名；
 * SITE_TITLE 由 SITE_NAME 派生（如需不同的全称，直接改 SITE_TITLE）。
 */
export const SITE_NAME = '福享送'
export const SITE_TITLE = `${SITE_NAME}点餐系统`
export const SITE_EN = 'FUXIANGSONG'

/** 角色元信息：徽章文案 / 英文缩写 / 主题色（暖色系） */
export const ROLE_META = {
  STUDENT: { label: '学生端', en: 'STUDENT', color: '#ff7a00' },
  MERCHANT: { label: '商家端', en: 'MERCHANT', color: '#e56400' },
  ADMIN: { label: '管理端', en: 'ADMIN', color: '#d99a00' }
}

/** 角色 → 平铺菜单（图标名来自 @element-plus/icons-vue，已全局注册） */
export const MENU_BY_ROLE = {
  STUDENT: [
    { path: '/student/home', title: '店铺列表', icon: 'Shop' },
    { path: '/student/cart', title: '购物车', icon: 'ShoppingCart' },
    { path: '/student/orders', title: '我的订单', icon: 'Tickets' },
    { path: '/student/reviews', title: '我的评价', icon: 'Star' },
    { path: '/student/ai', title: '福小厨', icon: 'MagicStick' }
  ],
  MERCHANT: [
    { path: '/merchant/home', title: '商家首页', icon: 'DataLine' },
    { path: '/merchant/profile', title: '店铺资料', icon: 'Shop' },
    { path: '/merchant/products', title: '菜品管理', icon: 'Dish' },
    { path: '/merchant/orders', title: '订单管理', icon: 'Tickets' },
    { path: '/merchant/reviews', title: '评价管理', icon: 'Star' }
  ],
  ADMIN: [
    { path: '/admin/users', title: '用户管理', icon: 'User' },
    { path: '/admin/merchants', title: '商家管理', icon: 'Shop' }
  ]
}