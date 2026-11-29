import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getToken, clearToken } from '@/utils/auth'

const service = axios.create({ baseURL: '/api', timeout: 30000 })

service.interceptors.request.use(cfg => {
  const t = getToken()
  if (t) cfg.headers.Authorization = 'Bearer ' + t
  return cfg
})

let relogin = false
service.interceptors.response.use(res => {
  if (res.config.responseType === 'blob') return res
  const d = res.data
  if (d.code === 200) return d
  if (d.code === 401) {
    if (!relogin) {
      relogin = true
      ElMessageBox.confirm('登录状态已过期，请重新登录', '提示', { confirmButtonText: '重新登录', showCancelButton: false, type: 'warning' })
        .finally(() => { relogin = false; clearToken(); location.href = '/admin/#/login' })
    }
    return Promise.reject(new Error(d.msg))
  }
  if (!res.config.silent) ElMessage.error(d.msg || '请求失败')
  return Promise.reject(new Error(d.msg))
}, err => {
  ElMessage.error(err.message?.includes('timeout') ? '请求超时' : '网络异常，请检查服务是否可用')
  return Promise.reject(err)
})

export default service
export const get = (url, params, cfg) => service.get(url, { params, ...cfg })
export const post = (url, data, cfg) => service.post(url, data, cfg)
export const put = (url, data, cfg) => service.put(url, data, cfg)
export const del = (url, cfg) => service.delete(url, cfg)

/** 下载文件（导出/模板），失败时解析 JSON 错误 */
export async function download(url, params, fallbackName) {
  const res = await service.get(url, { params, responseType: 'blob' })
  const blob = res.data
  if (blob.type && blob.type.includes('json')) {
    const j = JSON.parse(await blob.text())
    ElMessage.error(j.msg || '下载失败')
    throw new Error(j.msg)
  }
  const cd = res.headers['content-disposition'] || ''
  const m = cd.match(/filename\*=utf-8''(.+)/i)
  const name = m ? decodeURIComponent(m[1]) : (fallbackName || 'export.xlsx')
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = name
  a.click()
  URL.revokeObjectURL(a.href)
}
