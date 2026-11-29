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
const enc = s => btoa(unescape(encodeURIComponent(s))).split('').reverse().join('')
const dec = s => decodeURIComponent(escape(atob(s.split('').reverse().join(''))))
export function saveRemember(phone, pwd) { localStorage.setItem(REMEMBER, JSON.stringify({ u: phone, p: enc(pwd), expire: Date.now() + 30 * DAY })) }
export function loadRemember() {
  try { const o = JSON.parse(localStorage.getItem(REMEMBER)); if (!o || o.expire < Date.now()) return null; return { phone: o.u, password: dec(o.p) } } catch { return null }
}
export function clearRemember() { localStorage.removeItem(REMEMBER) }
