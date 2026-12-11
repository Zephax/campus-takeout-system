/**
 * 演示模式开关。
 *
 * 演示模式下所有学生端接口直接返回本地假数据，不发真实请求：
 * 既能在后端未启动时跑通页面，也避免用假 token 请求受保护接口被 401 登出。
 */
const DEMO_MODE_KEY = 'takeout.demoMode'

export function isDemoMode() {
  try {
    return localStorage.getItem(DEMO_MODE_KEY) === '1'
  } catch (e) {
    return false
  }
}

export function setDemoMode(enabled) {
  try {
    if (enabled) {
      localStorage.setItem(DEMO_MODE_KEY, '1')
    } else {
      localStorage.removeItem(DEMO_MODE_KEY)
    }
  } catch (e) {
    // 隐私模式下 localStorage 不可用，忽略即可
  }
}
