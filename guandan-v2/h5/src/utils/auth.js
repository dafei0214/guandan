const TOKEN = 'gd-h5-token'
const REMEMBER = 'gd-h5-remember'
const DAY = 86400000
export function getToken() {
  try {
    const o = JSON.parse(localStorage.getItem(TOKEN) || sessionStorage.getItem(TOKEN))
    if (!o) return null
    if (o.expire < Date.now()) { clearToken(); return null }
    return o.token
  } catch { return null }
}
/** keep=true 缓存登录状态30天 */
export function setToken(token, keep, expire) {
  clearToken()
  ;(keep ? localStorage : sessionStorage).setItem(TOKEN, JSON.stringify({ token, expire: expire || Date.now() + (keep ? 30 : 1) * DAY }))
}
export function clearToken() { localStorage.removeItem(TOKEN); sessionStorage.removeItem(TOKEN) }
// 仅记住登录手机号（禁止在 localStorage 持久化密码或可逆 Base64 密码）
export function saveRemember(phone) {
  if (!phone) return clearRemember()
  localStorage.setItem(REMEMBER, JSON.stringify({ u: phone, expire: Date.now() + 30 * DAY }))
}
export function loadRemember() {
  try {
    const o = JSON.parse(localStorage.getItem(REMEMBER))
    if (!o || o.expire < Date.now()) { localStorage.removeItem(REMEMBER); return null }
    if (o.p !== undefined) localStorage.setItem(REMEMBER, JSON.stringify({ u: o.u, expire: o.expire }))
    return { phone: o.u || '', password: '' }
  } catch { return null }
}
export function clearRemember() { localStorage.removeItem(REMEMBER) }
