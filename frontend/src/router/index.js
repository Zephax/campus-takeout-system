import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/common/Login.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/',
    component: () => import('@/layouts/BasicLayout.vue'),
    redirect: '/student/home',
    children: [
      { path: 'student/home', name: 'StudentHome', component: () => import('@/views/student/Home.vue'), meta: { title: '店铺列表' } },
      { path: 'student/shop/:id', name: 'ShopDetail', component: () => import('@/views/student/ShopDetail.vue'), meta: { title: '店铺详情' } },
      { path: 'student/cart', name: 'Cart', component: () => import('@/views/student/Cart.vue'), meta: { title: '购物车' } },
      { path: 'student/orders', name: 'Orders', component: () => import('@/views/student/Orders.vue'), meta: { title: '我的订单' } },
      { path: 'student/ai', name: 'AiAssistant', component: () => import('@/views/student/AiAssistant.vue'), meta: { title: 'AI 点餐助手' } },
      { path: 'merchant/home', name: 'MerchantHome', component: () => import('@/views/merchant/Home.vue'), meta: { title: '商家首页' } },
      { path: 'merchant/products', name: 'MerchantProducts', component: () => import('@/views/merchant/Products.vue'), meta: { title: '菜品管理' } },
      { path: 'merchant/orders', name: 'MerchantOrders', component: () => import('@/views/merchant/Orders.vue'), meta: { title: '订单管理' } },
      { path: 'admin/users', name: 'AdminUsers', component: () => import('@/views/admin/Users.vue'), meta: { title: '用户管理' } },
      { path: 'admin/merchants', name: 'AdminMerchants', component: () => import('@/views/admin/Merchants.vue'), meta: { title: '商家管理' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/student/home' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  if (to.meta.public) return true
  const userStore = useUserStore()
  if (!userStore.token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  return true
})

export default router
