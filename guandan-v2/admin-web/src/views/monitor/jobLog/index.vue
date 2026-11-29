<template>
  <CrudPage ref="crud" :config="config">
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
import { useRoute } from 'vue-router'
const route = useRoute()
const config = {
  title: '任务运行日志', api: '/admin/monitor/jobLog', perm: 'monitor:jobLog', noAdd: true, noEdit: true,
  defaultQuery: route.query.jobId ? { jobId: route.query.jobId } : {},
  search: [{ prop: 'jobName', label: '任务名称' }, { prop: 'status', label: '执行状态', type: 'dict', dict: 'sys_common_status' }, { prop: 'triggerType', label: '触发方式', type: 'select', options: [{ label: '定时触发', value: '定时触发' }, { label: '手动执行', value: '手动执行' }] }, { prop: 'jobId', label: '任务ID' }, { prop: 'createTime', label: '执行时间', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'jobName', label: '任务名称', link: true }, { prop: 'invokeTarget', label: '调用目标', minWidth: 180 },
    { prop: 'triggerType', label: '触发方式', minWidth: 90 }, { prop: 'status', label: '状态', dict: 'sys_common_status', minWidth: 70 }, { prop: 'message', label: '日志信息', minWidth: 300 },
    { prop: 'costTime', label: '耗时', formatter: r => r.costTime + ' ms', minWidth: 80 }, { prop: 'startTime', label: '开始时间', minWidth: 160 }
  ],
  detail: [{ prop: 'jobName', label: '任务名称' }, { prop: 'invokeTarget', label: '调用目标' }, { prop: 'triggerType', label: '触发方式' }, { prop: 'status', label: '执行状态', dict: 'sys_common_status' }, { prop: 'startTime', label: '开始时间' }, { prop: 'endTime', label: '结束时间' }, { prop: 'costTime', label: '耗时(ms)' }, { prop: 'createTime', label: '记录时间' }, { prop: 'message', label: '日志信息', span: 2 }, { prop: 'exceptionInfo', label: '异常信息', type: 'code', span: 2 }],
  toolbar: [{ label: '一键清空', perm: 'monitor:jobLog:clean', type: 'danger', icon: 'DeleteFilled', click: async c => {
    await ElMessageBox.confirm('确定清空全部任务运行日志吗？', '清空确认', { type: 'error', closeOnClickModal: false })
    const r = await c.del('/admin/monitor/jobLog/clean'); ElMessage.success(r.msg); c.load() } }]
}
</script>
