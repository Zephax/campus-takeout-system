import request from '@/utils/request'
import { withFallback, mockProductDetail } from './mock'

/** 菜品详情（仅上架）。 */
export const getProductDetail = (id) =>
  withFallback(
    () => request.get(`/products/${id}`),
    () => mockProductDetail(id)
  )
