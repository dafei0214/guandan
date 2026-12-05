// 令牌与“记住密码30天”本地存储
const TOKEN = 'gd-admin-token'
const REMEMBER = 'gd-admin-remember'
const DAY = 86400000

export function getToken() {
  try {
    const raw = localStorage.getItem(TOKEN) || sessionStorage.getItem(TOKEN)
    if (!raw) return null
    const o = JSON.parse(raw)
    if (o.expire && o.expire < Date.now()) { clearToken(); return null }
    return o.token
  } catch { return null }
}

/** remember=true 时缓存登录状态30天（localStorage），否则仅当前会话 */
export function setToken(token, remember, expireTime) {
  const v = JSON.stringify({ token, expire: expireTime || (Date.now() + (remember ? 30 * DAY : DAY)) })
  clearToken()
  ;(remember ? localStorage : sessionStorage).setItem(TOKEN, v)
}

export function clearToken() {
  localStorage.removeItem(TOKEN)
  sessionStorage.removeItem(TOKEN)
}

// 仅记住登录账号（禁止在 localStorage 持久化密码或可逆 Base64 密码，降低 XSS 泄露风险）
export function saveRemember(username) {
  if (!username) return clearRemember()
  localStorage.setItem(REMEMBER, JSON.stringify({ u: username, expire: Date.now() + 30 * DAY }))
}
export function loadRemember() {
  try {
    const o = JSON.parse(localStorage.getItem(REMEMBER))
    if (!o || o.expire < Date.now()) { localStorage.removeItem(REMEMBER); return null }
    // 自动清理历史版本遗留的 p 字段
    if (o.p !== undefined) localStorage.setItem(REMEMBER, JSON.stringify({ u: o.u, expire: o.expire }))
    return { username: o.u || '', password: '' }
  } catch { return null }
}
export function clearRemember() { localStorage.removeItem(REMEMBER) }
