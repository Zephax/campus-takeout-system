import { defineStore } from 'pinia'
import { setDemoMode } from '@/utils/demo'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    userInfo: JSON.parse(localStorage.getItem('userInfo') || 'null')
  }),
  getters: {
    isLogin: (state) => !!state.token,
    role: (state) => state.userInfo?.role || '',
    homePath: (state) => {
      if (state.userInfo?.role === 'MERCHANT') return '/merchant/home'
      if (state.userInfo?.role === 'ADMIN') return '/admin/users'
      return '/student/home'
    }
  },
  actions: {
    setToken(token) {
      this.token = token
      localStorage.setItem('token', token)
    },
    setUserInfo(info) {
      this.userInfo = info
      localStorage.setItem('userInfo', JSON.stringify(info))
    },
    logout() {
      this.token = ''
      this.userInfo = null
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      // 退出登录同时关闭演示模式，避免假数据残留到下一次真实登录
      setDemoMode(false)
    }
  }
})
