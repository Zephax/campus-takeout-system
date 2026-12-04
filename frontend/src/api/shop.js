import request from '@/utils/request'

export const getShopList = (params) => request.get('/shops', { params })
export const getShopDetail = (id) => request.get(`/shops/${id}`)
export const getShopProducts = (id, params) => request.get(`/shops/${id}/products`, { params })
