import request from '@/utils/request'

export const getProductDetail = (id) => request.get(`/products/${id}`)
