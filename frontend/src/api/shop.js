import request from '@/utils/request'
import { withFallback, mockShopPage, mockShopDetail, mockShopProducts, mockShopReviews } from './mock'

/**
 * 店铺接口：GET /shops（分页）、GET /shops/{id}、GET /shops/{id}/products、GET /shops/{id}/reviews。
 * 接口不可用时自动降级为演示数据。
 */
export const getShopList = (params) =>
  withFallback(
    () => request.get('/shops', { params }),
    () => mockShopPage(params)
  )

export const getShopDetail = (id) =>
  withFallback(
    () => request.get(`/shops/${id}`),
    () => mockShopDetail(id)
  )

export const getShopProducts = (shopId, params) =>
  withFallback(
    () => request.get(`/shops/${shopId}/products`, { params }),
    () => mockShopProducts(shopId, params)
  )

export const getShopReviews = (shopId, params) =>
  withFallback(
    () => request.get(`/shops/${shopId}/reviews`, { params }),
    () => mockShopReviews(shopId, params)
  )