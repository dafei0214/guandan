import axios from 'axios'
import { ElMessage } from 'element-plus'

const TOKEN_KEY = 'zhiyi_gd_pc_token'
const TOKEN_EXPIRE_KEY = 'zhiyi_gd_pc_token_exp'

export function getStoredToken(): string | null {
  const sessionToken = sessionStorage.getItem(TOKEN_KEY)
  if (sessionToken) return sessionToken
  const localToken = localStorage.getItem(TOKEN_KEY)
  const exp = Number(localStorage.getItem(TOKEN_EXPIRE_KEY) || 0)
  if (localToken && (!exp || Date.now() < exp)) {
    return localToken
  }
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(TOKEN_EXPIRE_KEY)
  return null
}

export function setStoredToken(token: string, rememberLogin: boolean, expireSeconds: number) {
  sessionStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(TOKEN_EXPIRE_KEY)
  if (rememberLogin) {
    localStorage.setItem(TOKEN_KEY, token)
    localStorage.setItem(TOKEN_EXPIRE_KEY, String(Date.now() + expireSeconds * 1000))
  } else {
    sessionStorage.setItem(TOKEN_KEY, token)
  }
}

export function clearStoredToken() {
  sessionStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(TOKEN_EXPIRE_KEY)
}

const request = axios.create({
  baseURL: '/api',
  timeout: 20000
})

request.interceptors.request.use((config) => {
  const token = getStoredToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (resp) => {
    if (resp.config.responseType === 'blob') {
      return resp
    }
    const res = resp.data
    if (res && typeof res.code === 'number') {
      if (res.code === 200) return res
      if (res.code === 401) {
        clearStoredToken()
        ElMessage.warning(res.message || '登录状态已失效，请重新登录')
        if (location.pathname !== '/login') {
          location.href = '/login'
        }
        return Promise.reject(new Error(res.message))
      }
      ElMessage.error(res.message || '操作失败')
      return Promise.reject(new Error(res.message || '操作失败'))
    }
    return res
  },
  (err) => {
    if (err.response?.status === 401) {
      clearStoredToken()
      if (location.pathname !== '/login') location.href = '/login'
    }
    const msg = err.response?.data?.message || err.message || '网络请求异常'
    ElMessage.error(msg)
    return Promise.reject(err)
  }
)

export async function downloadFile(url: string, fallbackName: string, params?: Record<string, any>) {
  const resp: any = await request.get(url, { params, responseType: 'blob' })
  const blob = new Blob([resp.data])
  const cd = resp.headers?.['content-disposition'] || ''
  let fileName = fallbackName
  const match = cd.match(/filename\*=UTF-8''(.+)/i)
  if (match && match[1]) {
    fileName = decodeURIComponent(match[1])
  }
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = fileName
  link.click()
  URL.revokeObjectURL(link.href)
}

export default request
