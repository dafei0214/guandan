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

// 简单混淆存储（避免明文），保存 30 天
const enc = s => btoa(unescape(encodeURIComponent(s))).split('').reverse().join('')
const dec = s => decodeURIComponent(escape(atob(s.split('').reverse().join(''))))

export function saveRemember(username, password) {
  localStorage.setItem(REMEMBER, JSON.stringify({ u: username, p: enc(password), expire: Date.now() + 30 * DAY }))
}
export function loadRemember() {
  try {
    const o = JSON.parse(localStorage.getItem(REMEMBER))
    if (!o || o.expire < Date.now()) { localStorage.removeItem(REMEMBER); return null }
    return { username: o.u, password: dec(o.p) }
  } catch { return null }
}
export function clearRemember() { localStorage.removeItem(REMEMBER) }
