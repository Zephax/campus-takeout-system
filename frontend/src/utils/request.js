import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const request = axios.create({
  baseURL: '/api',
  timeout: 10000
})

request.interceptors.request.use((config) => {
  const userStore = useUserStore()
  if (userStore.token) {
    config.headers.Authorization = `Bearer ${userStore.token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res.code !== 200) {
      // 业务错误打标：调用方据此区分“后端明确拒绝”和“接口不可用需降级”
      const error = new Error(res.message || 'Error')
      error.code = res.code
      error.isBusiness = true
      if (!response.config?.silent) {
        ElMessage.error(res.message || '请求失败')
      }
      return Promise.reject(error)
    }
    return res.data
  },
  (error) => {
    const status = error.response?.status
    if (status === 401) {
      useUserStore().logout()
      ElMessage.error('登录已过期，请重新登录')
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
    } else if (!error.config?.silent) {
      ElMessage.error(error.response?.data?.message || error.message || '网络错误')
    }
    return Promise.reject(error)
  }
)

export default request
