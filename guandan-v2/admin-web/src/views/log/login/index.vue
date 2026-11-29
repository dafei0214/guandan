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
async function loadStats() { const r = await get('/admin/log/login/stats', null, { silent: true }); Object.assign(stats, r.data) }
onMounted(loadStats)
const config = {
  title: '登录日志', api: '/admin/log/login', perm: 'log:login', noAdd: true, noEdit: true,
  search: [{ prop: 'username', label: '登录账号' }, { prop: 'ip', label: '登录IP' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_common_status' }, { prop: 'userType', label: '用户类型', type: 'dict', dict: 'sys_user_type' }, { prop: 'createTime', label: '登录时间', type: 'daterange' }],
  columns: [{ prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'username', label: '登录账号', link: true }, { prop: 'userType', label: '用户类型', dict: 'sys_user_type' }, { prop: 'ip', label: '登录IP', minWidth: 120 }, { prop: 'location', label: '登录地点' }, { prop: 'browser', label: '浏览器' }, { prop: 'os', label: '操作系统' }, { prop: 'status', label: '状态', dict: 'sys_common_status', minWidth: 70 }, { prop: 'msg', label: '提示消息', minWidth: 180 }, { prop: 'createTime', label: '登录时间', minWidth: 160 }],
  detail: null,
  
  toolbar: [{ label: '一键清空', perm: 'log:login:clean', type: 'danger', icon: 'DeleteFilled', click: async c => {
    await ElMessageBox.confirm('确定清空全部登录日志吗？此操作不可恢复。', '清空确认', { type: 'error', closeOnClickModal: false })
    const r = await c.del('/admin/log/login/clean'); ElMessage.success(r.msg); c.load(); loadStats() } }]
}
</script>
