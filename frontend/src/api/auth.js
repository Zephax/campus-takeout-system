import request from '@/utils/request'

/**
 * 认证接口。登录不参与演示数据降级：没有真实 token 时请走“演示模式”。
 */
export const login = (data) => request.post('/auth/login', data)
export const register = (data) => request.post('/auth/register', data)
export const getInfo = () => request.get('/auth/info')
export const registerMerchant = (data) => request.post('/auth/register/merchant', data)
