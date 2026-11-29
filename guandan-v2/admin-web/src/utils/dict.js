import { reactive } from 'vue'
import { get } from '@/api/request'

const cache = reactive({})
const pending = {}

/** 加载字典（带缓存），返回 { type: [{label,value,tag}] } 响应式对象 */
export function useDict(...types) {
  const need = types.filter(t => !cache[t] && !pending[t])
  if (need.length) {
    const p = get('/common/dict', { types: need.join(',') }).then(r => {
      for (const [k, v] of Object.entries(r.data)) {
        cache[k] = v.map(d => ({ label: d.dictLabel, value: d.dictValue, tag: d.tagType }))
      }
    }).finally(() => need.forEach(t => delete pending[t]))
    need.forEach(t => (pending[t] = p))
  }
  return cache
}

export function dictLabel(type, value) {
  const list = cache[type]
  if (!list || value === null || value === undefined) return value ?? ''
  const d = list.find(x => String(x.value) === String(value))
  return d ? d.label : value
}

export function clearDictCache() { Object.keys(cache).forEach(k => delete cache[k]) }
