import axios from 'axios'
import { showToast, showFailToast } from 'vant'
import { getToken, clearToken } from '@/utils/auth'
import router from '@/router'

const service = axios.create({ baseURL: '/api', timeout: 20000 })
service.interceptors.request.use(cfg => {
  const t = getToken()
  if (t) cfg.headers.Authorization = 'Bearer ' + t
  return cfg
})
service.interceptors.response.use(res => {
  const d = res.data
  if (d.code === 200) return d
  if (d.code === 401) {
    clearToken()
    showToast('请先登录')
    router.push({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
    return Promise.reject(new Error(d.msg))
  }
  if (!res.config.silent) showFailToast({ message: d.msg || '请求失败', wordBreak: 'break-word' })
  return Promise.reject(new Error(d.msg))
}, err => {
  showFailToast('网络开小差了')
  return Promise.reject(err)
})
export default service
export const get = (url, params, cfg) => service.get(url, { params, ...cfg })
export const post = (url, data, cfg) => service.post(url, data, cfg)
export const put = (url, data, cfg) => service.put(url, data, cfg)
export const del = (url, params, cfg) => service.delete(url, { params, ...cfg })
