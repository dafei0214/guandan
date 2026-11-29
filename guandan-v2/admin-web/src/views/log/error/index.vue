<template>
  <CrudPage ref="crud" :config="config">
    <template #summary>
      <div class="log-stats">
        <div class="ls"><span class="n">{{ stats.total }}</span><span class="l">累计</span></div>
        <div class="ls"><span class="n">{{ stats.today }}</span><span class="l">今日</span></div>
        <div class="ls warn"><span class="n">{{ stats.fail }}</span><span class="l">未处理</span></div>
        <div class="trend">
          <span class="l">近7日</span>
          <div class="bars"><div v-for="t in stats.trend" :key="t.date" class="bar" :title="t.date + '：' + t.count">
            <i :style="{ height: Math.max(3, t.count / Math.max(1, ...stats.trend.map(x => x.count)) * 26) + 'px' }" /><em>{{ t.date.slice(3) }}</em></div></div>
        </div>
      </div>
    </template>
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
import { onMounted, reactive } from 'vue'
import { get } from '@/api/request'
const stats = reactive({ total: 0, today: 0, fail: 0, trend: [] })
async function loadStats() { const r = await get('/admin/log/error/stats', null, { silent: true }); Object.assign(stats, r.data) }
onMounted(loadStats)
const config = {
  title: '异常日志', api: '/admin/log/error', perm: 'log:error', noAdd: true, noEdit: true,
  search: [{ prop: 'exceptionName', label: '异常类型' }, { prop: 'requestUri', label: '请求地址' }, { prop: 'handled', label: '处理状态', type: 'dict', dict: 'sys_handle_status' }, { prop: 'source', label: '异常来源' }, { prop: 'username', label: '操作人员' }, { prop: 'createTime', label: '发生时间', type: 'daterange' }],
  columns: [{ prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'source', label: '来源', minWidth: 120 }, { prop: 'exceptionName', label: '异常类型', link: true, minWidth: 220, formatter: r => r.exceptionName?.split('.').pop() }, { prop: 'message', label: '异常信息', minWidth: 240 }, { prop: 'requestUri', label: '请求地址', minWidth: 160 }, { prop: 'username', label: '操作人' }, { prop: 'handled', label: '状态', dict: 'sys_handle_status', minWidth: 80 }, { prop: 'createTime', label: '发生时间', minWidth: 160 }],
  detail: [{ prop: 'source', label: '异常来源' }, { prop: 'exceptionName', label: '异常类型' }, { prop: 'requestMethod', label: '请求方式' }, { prop: 'requestUri', label: '请求地址' }, { prop: 'username', label: '操作人员' }, { prop: 'ip', label: 'IP' }, { prop: 'handled', label: '处理状态', dict: 'sys_handle_status' }, { prop: 'createTime', label: '发生时间' }, { prop: 'message', label: '异常信息', span: 2 }, { prop: 'stackTrace', label: '堆栈信息', type: 'code', span: 2 }],
  help: '异常日志用于监控系统运行状态：接口未知异常、定时任务失败都会自动记录。处理后可标记为“已处理”，便于跟踪。',
  actions: [{ label: '标记已处理', perm: 'log:error:edit', show: r => r.handled === 0, click: async (r, c) => { await c.put('/admin/log/error/handle/' + r.id); ElMessage.success('已标记'); c.load(); loadStats() } }],
  toolbar: [{ label: '一键清空', perm: 'log:error:clean', type: 'danger', icon: 'DeleteFilled', click: async c => {
    await ElMessageBox.confirm('确定清空全部异常日志吗？此操作不可恢复。', '清空确认', { type: 'error', closeOnClickModal: false })
    const r = await c.del('/admin/log/error/clean'); ElMessage.success(r.msg); c.load(); loadStats() } }]
}
</script>
