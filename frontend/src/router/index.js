import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { resetApiStatus } from '@/api/mock'
import { SITE_TITLE } from '@/utils/constants'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/common/Login.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/common/Register.vue'),
    meta: { public: true, title: '注册' }
  },
  {
    path: '/',
    component: () => import('@/layouts/BasicLayout.vue'),
    redirect: '/student/home',
    children: [
      { path: 'student/home', name: 'StudentHome', component: () => import('@/views/student/Home.vue'), meta: { title: '店铺列表', roles: ['STUDENT'] } },
      { path: 'student/shop/:id', name: 'ShopDetail', component: () => import('@/views/student/ShopDetail.vue'), meta: { title: '店铺详情', roles: ['STUDENT'] } },
      { path: 'student/cart', name: 'Cart', component: () => import('@/views/student/Cart.vue'), meta: { title: '购物车', roles: ['STUDENT'] } },
      { path: 'student/orders', name: 'Orders', component: () => import('@/views/student/Orders.vue'), meta: { title: '我的订单', roles: ['STUDENT'] } },
      { path: 'student/ai', name: 'AiAssistant', component: () => import('@/views/student/AiAssistant.vue'), meta: { title: 'AI 点餐助手', roles: ['STUDENT'] } },
      { path: 'merchant/home', name: 'MerchantHome', component: () => import('@/views/merchant/Home.vue'), meta: { title: '商家首页', roles: ['MERCHANT'] } },
      { path: 'merchant/products', name: 'MerchantProducts', component: () => import('@/views/merchant/Products.vue'), meta: { title: '菜品管理', roles: ['MERCHANT'] } },
      { path: 'merchant/orders', name: 'MerchantOrders', component: () => import('@/views/merchant/Orders.vue'), meta: { title: '订单管理', roles: ['MERCHANT'] } },
      { path: 'merchant/shop', name: 'MerchantShop', component: () => import('@/views/merchant/Shop.vue'), meta: { title: '店铺设置', roles: ['MERCHANT'] } },
      { path: 'admin/users', name: 'AdminUsers', component: () => import('@/views/admin/Users.vue'), meta: { title: '用户管理', roles: ['ADMIN'] } },
      { path: 'admin/merchants', name: 'AdminMerchants', component: () => import('@/views/admin/Merchants.vue'), meta: { title: '商家管理', roles: ['ADMIN'] } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/student/home' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  // 每次进入新页面重置降级标记，页内的“演示数据”提示只反映本次加载结果
  resetApiStatus()
  document.title = to.meta.title ? `${to.meta.title} · ${SITE_TITLE}` : SITE_TITLE
  if (to.meta.public) return true
  const userStore = useUserStore()
  if (!userStore.token || !userStore.role) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  // 角色越权访问：跳回当前角色自己的首页，避免跨端查看
  if (to.meta.roles && !to.meta.roles.includes(userStore.role)) {
    return { path: userStore.homePath }
  }
  return true
})

export default router