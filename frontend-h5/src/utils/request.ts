import axios from 'axios'
import { showFailToast } from 'vant'

const TOKEN_KEY = 'zhiyi_gd_h5_token'
const EXP_KEY = 'zhiyi_gd_h5_token_exp'

export function getH5Token(): string | null {
  const s = sessionStorage.getItem(TOKEN_KEY)
  if (s) return s
  const l = localStorage.getItem(TOKEN_KEY)
  const exp = Number(localStorage.getItem(EXP_KEY) || 0)
  if (l && (!exp || Date.now() < exp)) return l
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(EXP_KEY)
  return null
}

export function setH5Token(token: string, remember: boolean, expireSec = 30 * 24 * 3600) {
  sessionStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(EXP_KEY)
  if (remember) {
    localStorage.setItem(TOKEN_KEY, token)
    localStorage.setItem(EXP_KEY, String(Date.now() + expireSec * 1000))
  } else {
    sessionStorage.setItem(TOKEN_KEY, token)
  }
}

export function clearH5Token() {
  sessionStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(EXP_KEY)
}

const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

request.interceptors.request.use((config) => {
  const token = getH5Token()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

request.interceptors.response.use(
  (resp) => {
    const res = resp.data
    if (res && typeof res.code === 'number') {
      if (res.code === 200) return res
      if (res.code === 401) {
        clearH5Token()
      }
      showFailToast(res.message || '请求失败')
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    return res
  },
  (err) => {
    const msg = err.response?.data?.message || err.message || '网络异常'
    showFailToast(msg)
    return Promise.reject(err)
  }
)

export default request
