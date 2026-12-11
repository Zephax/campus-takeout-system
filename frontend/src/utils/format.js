/**
 * 展示层格式化工具。金额只用于展示，真实金额一律以后端返回为准。
 */

export function formatMoney(value) {
  const num = Number(value ?? 0)
  return Number.isFinite(num) ? num.toFixed(2) : '0.00'
}

/**
 * 兼容后端 LocalDateTime 序列化结果（2026-12-04T12:30:00）与普通时间戳。
 */
export function formatDateTime(value) {
  if (!value) return '-'
  const date = new Date(String(value).replace(' ', 'T'))
  if (Number.isNaN(date.getTime())) return String(value)
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}
