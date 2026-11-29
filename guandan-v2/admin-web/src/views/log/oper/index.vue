<template>
  <CrudPage ref="crud" :config="config">
    <template #summary>
      <div class="log-stats">
        <div class="ls"><span class="n">{{ stats.total }}</span><span class="l">累计</span></div>
        <div class="ls"><span class="n">{{ stats.today }}</span><span class="l">今日</span></div>
        <div class="ls warn"><span class="n">{{ stats.fail }}</span><span class="l">失败</span></div>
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
async function loadStats() { const r = await get('/admin/log/oper/stats', null, { silent: true }); Object.assign(stats, r.data) }
onMounted(loadStats)
const config = {
  title: '操作日志', api: '/admin/log/oper', perm: 'log:oper', noAdd: true, noEdit: true,
  search: [{ prop: 'title', label: '操作模块' }, { prop: 'operName', label: '操作人员' }, { prop: 'businessType', label: '业务类型', type: 'dict', dict: 'sys_oper_type' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_common_status' }, { prop: 'operUrl', label: '请求地址' }, { prop: 'requestMethod', label: '请求方式', type: 'select', options: ['GET','POST','PUT','DELETE'].map(v => ({ label: v, value: v })) }, { prop: 'createTime', label: '操作时间', type: 'daterange' }],
  columns: [{ prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'title', label: '操作模块', link: true }, { prop: 'businessType', label: '业务类型', dict: 'sys_oper_type', minWidth: 90 }, { prop: 'operName', label: '操作人员' }, { prop: 'requestMethod', label: '方式', minWidth: 70 }, { prop: 'operUrl', label: '请求地址', minWidth: 200 }, { prop: 'operIp', label: 'IP', minWidth: 120 }, { prop: 'status', label: '状态', dict: 'sys_common_status', minWidth: 70 }, { prop: 'costTime', label: '耗时', formatter: r => r.costTime + ' ms', minWidth: 80 }, { prop: 'createTime', label: '操作时间', minWidth: 160 }],
  detail: [{ prop: 'title', label: '操作模块' }, { prop: 'businessType', label: '业务类型', dict: 'sys_oper_type' }, { prop: 'operName', label: '操作人员' }, { prop: 'operIp', label: '操作IP' }, { prop: 'requestMethod', label: '请求方式' }, { prop: 'operUrl', label: '请求地址' }, { prop: 'method', label: '方法', span: 2 }, { prop: 'status', label: '状态', dict: 'sys_common_status' }, { prop: 'costTime', label: '耗时(ms)' }, { prop: 'createTime', label: '操作时间' }, { prop: 'errorMsg', label: '错误消息' }, { prop: 'operParam', label: '请求参数', type: 'code', span: 2 }, { prop: 'jsonResult', label: '返回结果', type: 'code', span: 2 }],
  
  toolbar: [{ label: '一键清空', perm: 'log:oper:clean', type: 'danger', icon: 'DeleteFilled', click: async c => {
    await ElMessageBox.confirm('确定清空全部操作日志吗？此操作不可恢复。', '清空确认', { type: 'error', closeOnClickModal: false })
    const r = await c.del('/admin/log/oper/clean'); ElMessage.success(r.msg); c.load(); loadStats() } }]
}
</script>
