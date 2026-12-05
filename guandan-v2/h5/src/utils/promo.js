const KEY = 'gd_promo_attr'
const DEFAULT_DAYS = 7

/** 保存推广归因（默认最后一次点击生效，7天有效） */
export function savePromoAttr(code, channel, days = DEFAULT_DAYS) {
  const c = (code || '').trim().toUpperCase()
  const ch = (channel || '').trim().toUpperCase()
  if (!c && !ch) return
  try {
    localStorage.setItem(KEY, JSON.stringify({
      code: c || undefined,
      channel: ch || undefined,
      expireAt: Date.now() + days * 86400 * 1000
    }))
  } catch { /* ignore */ }
}

/** 读取未过期的推广归因 */
export function loadPromoAttr() {
  try {
    const raw = localStorage.getItem(KEY)
    if (!raw) return null
    const d = JSON.parse(raw)
    if (!d || (d.expireAt && Date.now() > d.expireAt)) {
      localStorage.removeItem(KEY)
      return null
    }
    return d
  } catch { return null }
}

/** 清除归因（注册成功后） */
export function clearPromoAttr() {
  try { localStorage.removeItem(KEY) } catch { /* ignore */ }
}

/** 生成匿名访客标识（用于 UV 追踪） */
export function visitorKey() {
  const k = 'gd_visitor_id'
  try {
    let v = localStorage.getItem(k)
    if (!v) {
      v = 'v-' + Math.random().toString(36).slice(2, 10) + Date.now().toString(36)
      localStorage.setItem(k, v)
    }
    return v
  } catch { return 'v-anon' }
}
