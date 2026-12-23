import { defineStore } from 'pinia'
import { getAdminPendingSummary } from '@/api/admin'

/**
 * 管理端待审核任务汇总（红点数据源）。
 * 侧边栏菜单角标、顶部铃铛红点、商家管理页三个 tab 数量共用本 store，保证三处同步。
 */

const POLL_INTERVAL = 30000

const emptySummary = () => ({
  merchantPending: 0,
  shopChangePending: 0,
  reportPending: 0,
  total: 0
})

let timer = null

export const useAdminPendingStore = defineStore('adminPending', {
  state: () => ({
    summary: emptySummary()
  }),
  getters: {
    merchantPending: (state) => Number(state.summary.merchantPending) || 0,
    shopChangePending: (state) => Number(state.summary.shopChangePending) || 0,
    reportPending: (state) => Number(state.summary.reportPending) || 0,
    total: (state) => Number(state.summary.total) || 0
  },
  actions: {
    async refresh() {
      try {
        const data = await getAdminPendingSummary()
        this.summary = {
          merchantPending: Number(data?.merchantPending) || 0,
          shopChangePending: Number(data?.shopChangePending) || 0,
          reportPending: Number(data?.reportPending) || 0,
          total: Number(data?.total) || 0
        }
      } catch (e) {
        // 静默保留上次结果，不阻塞页面；下一轮轮询自动重试
      }
    },
    startPolling() {
      if (timer) return
      this.refresh()
      timer = setInterval(() => {
        if (document.hidden) return
        this.refresh()
      }, POLL_INTERVAL)
    },
    stopPolling() {
      if (timer) {
        clearInterval(timer)
        timer = null
      }
    },
    reset() {
      this.stopPolling()
      this.summary = emptySummary()
    }
  }
})
