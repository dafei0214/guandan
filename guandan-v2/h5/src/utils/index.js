import dayjs from 'dayjs'
import { reactive } from 'vue'
import { get } from '@/api/request'

export const RANKS = { 1: '新手', 2: '青铜', 3: '白银', 4: '黄金', 5: '铂金', 6: '钻石', 7: '大师', 8: '宗师' }
export const RANK_COLORS = { 1: '#8e8e93', 2: '#b0763f', 3: '#8e9aab', 4: '#ff9f0a', 5: '#30b0c7', 6: '#0a84ff', 7: '#af52de', 8: '#ff3b30' }
export const MATCH_STATUS = { 0: ['招募中', 'green'], 1: ['已满员', 'orange'], 2: ['已结束', 'gray'], 3: ['已取消', 'gray'] }
export const EVENT_STATUS = { 0: ['报名中', 'green'], 1: ['进行中', 'orange'], 2: ['已结束', 'gray'], 3: ['已取消', 'gray'] }
export const COURSE_STATUS = { 0: ['报名中', 'green'], 1: ['已满员', 'orange'], 2: ['已结课', 'gray'], 3: ['已下架', 'gray'] }

const WEEK = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
export function friendlyTime(v) {
  if (!v) return ''
  const d = dayjs(v), now = dayjs()
  const hm = d.format('HH:mm')
  if (d.isSame(now, 'day')) return '今天 ' + hm
  if (d.isSame(now.add(1, 'day'), 'day')) return '明天 ' + hm
  if (d.isSame(now.add(2, 'day'), 'day')) return '后天 ' + hm
  if (d.isSame(now.subtract(1, 'day'), 'day')) return '昨天 ' + hm
  return d.format('M月D日') + ' ' + WEEK[d.day()] + ' ' + hm
}
export const fmt = (v, f = 'YYYY-MM-DD HH:mm') => (v ? dayjs(v).format(f) : '')

const dictCache = reactive({})
export function useDict(...types) {
  const need = types.filter(t => !dictCache[t])
  if (need.length) get('/common/dict', { types: need.join(',') }, { silent: true }).then(r => {
    for (const [k, v] of Object.entries(r.data)) dictCache[k] = v.map(d => ({ text: d.dictLabel, value: Number(d.dictValue) }))
  })
  return dictCache
}

/** 获取定位（失败不影响使用） */
export function getLocation() {
  return new Promise(resolve => {
    if (!navigator.geolocation) return resolve(null)
    navigator.geolocation.getCurrentPosition(p => resolve({ lng: p.coords.longitude, lat: p.coords.latitude }), () => resolve(null), { timeout: 3000, maximumAge: 600000 })
  })
}

/** 字典标签 */
export const dictLabel = (dict, type, v) => (dict[type] || []).find(d => d.value === Number(v))?.text || ''
