<template>
  <CrudPage ref="crud" :config="config">
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
import { useRouter } from 'vue-router'
const router = useRouter()
const config = {
  title: '定时任务', api: '/admin/monitor/job', perm: 'monitor:job', importable: false, nameField: 'jobName',
  help: '调用目标格式：Bean名.方法名(参数)，如 sysTask.cleanDisk()。仅允许系统任务包内的 Bean。\nCron 为 6 位（秒 分 时 日 月 周），如 0 0 3 * * ? 表示每天 3 点。\n服务重启后“运行中”的任务会自动恢复启动；健康检查任务也会自动恢复异常中断的任务。',
  search: [{ prop: 'jobName', label: '任务名称' }, { prop: 'jobGroup', label: '任务分组', type: 'dict', dict: 'sys_job_group' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_job_status' }, { prop: 'invokeTarget', label: '调用目标' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'jobName', label: '任务名称', link: true, minWidth: 140 }, { prop: 'jobGroup', label: '分组', dict: 'sys_job_group', minWidth: 90 },
    { prop: 'invokeTarget', label: '调用目标', minWidth: 190 }, { prop: 'cronExpression', label: 'Cron表达式', minWidth: 130 }, { prop: 'status', label: '状态', dict: 'sys_job_status', minWidth: 80 },
    { prop: 'nextFireTime', label: '下次执行', sortable: false, minWidth: 160 }, { prop: 'remark', label: '备注', minWidth: 200 }
  ],
  form: [
    { prop: 'jobName', label: '任务名称', required: true }, { prop: 'jobGroup', label: '任务分组', type: 'dict', dict: 'sys_job_group' },
    { prop: 'invokeTarget', label: '调用目标', required: true, span: 24, help: '可用：sysTask.cleanDisk() 磁盘清理、sysTask.cleanLogs() 日志清理、sysTask.healthCheck() 健康检查、gdTask.refreshStatus() 状态流转、gdTask.expire() 过期处理' },
    { prop: 'cronExpression', label: 'Cron表达式', required: true, help: '秒 分 时 日 月 周\n每分钟：0 */1 * * * ?\n每天3点：0 0 3 * * ?\n每周一9点：0 0 9 ? * MON' },
    { prop: 'concurrent', label: '允许并发', type: 'radio', dict: 'sys_yes_no' }, { prop: 'status', label: '状态', type: 'radio', dict: 'sys_job_status' },
    { prop: 'remark', label: '备注', type: 'textarea' }
  ],
  defaults: { jobGroup: 1, concurrent: 0, status: 1 },
  actions: [
    { label: '启动', perm: 'monitor:job:status', type: 'success', show: r => r.status === 1, click: async (r, c) => { const res = await c.put('/admin/monitor/job/status', { id: r.id, status: 0 }); ElMessage.success(res.msg); c.load() } },
    { label: '停止', perm: 'monitor:job:status', type: 'warning', show: r => r.status === 0, click: async (r, c) => {
      await ElMessageBox.confirm(`确定停止任务【${r.jobName}】？`, '提示', { type: 'warning', closeOnClickModal: false })
      const res = await c.put('/admin/monitor/job/status', { id: r.id, status: 1 }); ElMessage.success(res.msg); c.load() } },
    { label: '执行一次', perm: 'monitor:job:status', click: async (r, c) => { const res = await c.put('/admin/monitor/job/run/' + r.id); ElMessage.success(res.msg) } },
    { label: '运行日志', perm: 'monitor:jobLog:list', click: r => router.push({ path: '/monitor/jobLog', query: { jobId: r.id } }) }
  ]
}
</script>
