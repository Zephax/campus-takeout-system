import { defineStore } from 'pinia'
import { getMyShop, updateShopStatus } from '@/api/merchant'

/**
 * 商家店铺的共享状态：店名与营业状态在顶部栏、店铺设置页之间同步。
 *
 * - load()：登录商家后拉取一次店铺资料，填充店名与营业状态；
 * - toggleStatus()：切换营业状态并同步本地状态，顶部栏标签实时联动。
 */
export const useMerchantShopStore = defineStore('merchantShop', {
  state: () => ({
    shopName: '',
    businessStatus: ''
  }),
  getters: {
    isOpen: (state) => state.businessStatus === 'OPEN'
  },
  actions: {
    async load() {
      const data = await getMyShop()
      this.shopName = data?.shopName || ''
      this.businessStatus = data?.businessStatus || ''
      return data
    },
    async toggleStatus(businessStatus) {
      const data = await updateShopStatus(businessStatus)
      this.businessStatus = data?.businessStatus || businessStatus
      return data
    },
    reset() {
      this.shopName = ''
      this.businessStatus = ''
    }
  }
})