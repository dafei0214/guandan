import { reactive, ref } from 'vue'
import { get } from '@/api/request'

/** 下拉刷新 + 上滑加载下一页（无分页组件） */
export function useList(url, paramsFn = () => ({}), pageSize = 10) {
  const list = ref([])
  const state = reactive({ loading: false, finished: false, refreshing: false, error: false, pageNum: 1 })
  async function onLoad() {
    try {
      const r = await get(typeof url === 'function' ? url() : url, { pageNum: state.pageNum, pageSize, ...paramsFn() }, { silent: state.pageNum > 1 })
      if (state.refreshing) { list.value = []; state.refreshing = false }
      list.value.push(...r.data.records)
      state.finished = !r.data.hasMore
      state.pageNum++
    } catch { state.error = true } finally { state.loading = false }
  }
  function onRefresh() {
    state.finished = false
    state.pageNum = 1
    state.refreshing = true
    state.loading = true
    onLoad()
  }
  function reset() { list.value = []; state.pageNum = 1; state.finished = false; state.loading = true; onLoad() }
  return { list, state, onLoad, onRefresh, reset }
}
