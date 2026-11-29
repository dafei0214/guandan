<template>
  <div class="single-screen-page">
    <div class="filter-bar">
      <div class="filter-left">
        <el-segmented v-model="activeTab" :options="tabOptions" @change="onTabChange" />
        <template v-if="activeTab !== 'monitor'">
          <el-input v-model="query.keyword" placeholder="任务名称 / 处理器 / 输出" clearable style="width: 200px" @keyup.enter="search" />
          <el-button type="primary" @click="search">查询</el-button>
        </template>
        <HelpTip
          title="定时任务与服务自愈说明"
          content="支持定时任务启停、立即执行与日志一键清空；内置「定时清理磁盘任务」释放临时空间；服务运行监控内置自动启动恢复守卫，可点击「故障演练」验证异常自动拉起闭环。"
          :width="320"
        />
      </div>

      <div class="filter-right">
        <el-button v-if="activeTab === 'jobs'" v-perm="'sys:job:add'" type="primary" @click="openJobForm()">
          <el-icon><Plus /></el-icon>新增任务
        </el-button>
        <el-button v-if="activeTab === 'logs'" v-perm="'sys:job:log:clear'" type="danger" plain @click="clearJobLogs">
          <el-icon><Delete /></el-icon>一键清空运行日志
        </el-button>
        <el-button v-if="activeTab === 'monitor'" v-perm="'sys:monitor:recover'" type="primary" @click="runCheckAll">
          <el-icon><Refresh /></el-icon>立即全量巡检与自愈
        </el-button>
      </div>
    </div>

    <!-- Tab 1: 定时任务列表 -->
    <div v-if="activeTab === 'jobs'" class="table-panel">
      <div class="table-holder">
        <el-table v-loading="loading" :data="jobs" height="100%" stripe border>
          <el-table-column prop="id" label="ID" width="68" align="center" />
          <el-table-column prop="jobName" label="任务名称" min-width="180" show-overflow-tooltip>
            <template #default="{ row }"><span class="clickable-link" @click="openJobForm(row)">{{ row.jobName }}</span></template>
          </el-table-column>
          <el-table-column prop="invokeTarget" label="执行处理器" min-width="160" show-overflow-tooltip />
          <el-table-column prop="cronExpression" label="Cron表达式" width="135" align="center" />
          <el-table-column prop="status" label="运行状态" width="90" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '运行中' : '已停止' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="lastRunTime" label="上次执行时间" width="150">
            <template #default="{ row }">{{ fmtTime(row.lastRunTime) }}</template>
          </el-table-column>
          <el-table-column prop="lastRunResult" label="上次执行结果" min-width="210" show-overflow-tooltip />
          <el-table-column label="操作" width="215" align="center" fixed="right">
            <template #default="{ row }">
              <el-button link :type="row.status === 1 ? 'warning' : 'success'" size="small" @click="toggleJob(row)">
                {{ row.status === 1 ? '停止' : '启动' }}
              </el-button>
              <el-button link type="primary" size="small" @click="runJobOnce(row)">立即执行</el-button>
              <el-button link type="primary" size="small" @click="openJobForm(row)">编辑</el-button>
              <el-button link type="danger" size="small" @click="delJob(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <RichPagination v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" :total="total" @change="loadJobs" />
    </div>

    <!-- Tab 2: 任务运行日志 -->
    <div v-else-if="activeTab === 'logs'" class="table-panel">
      <div class="table-holder">
        <el-table v-loading="loading" :data="jobLogs" height="100%" stripe border>
          <el-table-column prop="id" label="日志ID" width="76" align="center" />
          <el-table-column prop="jobName" label="任务名称" min-width="180" show-overflow-tooltip />
          <el-table-column prop="invokeTarget" label="执行处理器" min-width="150" show-overflow-tooltip />
          <el-table-column prop="status" label="结果" width="76" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '成功' : '失败' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="durationMs" label="耗时" width="80" align="center">
            <template #default="{ row }">{{ row.durationMs }}ms</template>
          </el-table-column>
          <el-table-column prop="outputMessage" label="执行输出摘要" min-width="290" show-overflow-tooltip />
          <el-table-column prop="createTime" label="执行时间" width="155">
            <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
          </el-table-column>
        </el-table>
      </div>
      <RichPagination v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" :total="total" @change="loadJobLogs" />
    </div>

    <!-- Tab 3: 服务运行监控与自动启动恢复 -->
    <div v-else class="monitor-wrap">
      <div class="runtime-row">
        <div class="rt-card">
          <span class="rt-lbl">JVM 堆内存使用</span>
          <b class="rt-val tabular-num">{{ runtime.jvmUsedMb || 0 }} / {{ runtime.jvmMaxMb || 0 }} MB ({{ runtime.jvmUsagePct || 0 }}%)</b>
        </div>
        <div class="rt-card">
          <span class="rt-lbl">磁盘可用空间</span>
          <b class="rt-val tabular-num">可用 {{ runtime.diskFreeGb || 0 }} GB / 总计 {{ runtime.diskTotalGb || 0 }} GB</b>
        </div>
        <div class="rt-card">
          <span class="rt-lbl">活跃定时任务 / CPU核数</span>
          <b class="rt-val tabular-num">{{ runtime.activeScheduledJobs || 0 }} 个任务 · {{ runtime.cpuCores || 0 }} 核</b>
        </div>
        <div class="rt-card">
          <span class="rt-lbl">运行环境</span>
          <b class="rt-val">Java {{ runtime.javaVersion }} · {{ runtime.osName }}</b>
        </div>
      </div>

      <div class="table-panel">
        <div class="table-holder">
          <el-table v-loading="loading" :data="services" height="100%" stripe border>
            <el-table-column prop="serviceName" label="受监控核心服务" min-width="160" />
            <el-table-column prop="endpoint" label="探活地址" min-width="195" show-overflow-tooltip />
            <el-table-column prop="status" label="运行状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag size="small" :type="row.status === 'UP' ? 'success' : (row.status === 'DEGRADED' ? 'warning' : 'danger')">
                  {{ row.status }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="autoRecover" label="自动启动恢复" width="110" align="center">
              <template #default="{ row }">
                <el-switch
                  :model-value="row.autoRecover === 1"
                  @change="(v: any) => toggleAutoRecover(row, v ? 1 : 0)"
                />
              </template>
            </el-table-column>
            <el-table-column prop="recoverCount" label="累计自愈" width="84" align="center">
              <template #default="{ row }"><b>{{ row.recoverCount }} 次</b></template>
            </el-table-column>
            <el-table-column prop="healthDetail" label="健康状态与自愈记录" min-width="240" show-overflow-tooltip />
            <el-table-column label="运维操作" width="155" align="center" fixed="right">
              <template #default="{ row }">
                <el-button link type="warning" size="small" @click="simulateFault(row)">故障演练</el-button>
                <el-button link type="success" size="small" @click="manualRecover(row)">拉起恢复</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </div>

    <!-- 新增/编辑任务弹窗（点击外部区域不关闭） -->
    <el-dialog v-model="jobDialogVisible" :title="jobForm.id ? '编辑定时任务' : '新增定时任务'" width="760px" :close-on-click-modal="false" class="wide-dialog">
      <el-form :model="jobForm" label-width="105px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="任务名称" required><el-input v-model="jobForm.jobName" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="任务分组">
              <el-select v-model="jobForm.jobGroup" style="width: 100%">
                <el-option value="MONITOR" label="MONITOR (运维监控)" />
                <el-option value="SOCIAL" label="SOCIAL (约局社交)" />
                <el-option value="MARKETING" label="MARKETING (营销券)" />
                <el-option value="BUSINESS" label="BUSINESS (竞技业务)" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="执行处理器" required>
              <el-select v-model="jobForm.invokeTarget" allow-create filterable style="width: 100%">
                <el-option value="diskCleanupTask" label="diskCleanupTask (定时清理磁盘)" />
                <el-option value="serviceHealthGuardTask" label="serviceHealthGuardTask (服务巡检自愈)" />
                <el-option value="matchExpireCleanupTask" label="matchExpireCleanupTask (过期约局归档)" />
                <el-option value="couponExpireTask" label="couponExpireTask (体验券过期巡检)" />
                <el-option value="rankCacheSyncTask" label="rankCacheSyncTask (段位榜刷新)" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Cron表达式" required><el-input v-model="jobForm.cronExpression" placeholder="如: 0 0 3 * * ?" /></el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="任务说明"><el-input v-model="jobForm.remark" type="textarea" :rows="2" /></el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="jobDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveJob">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import HelpTip from '@/components/HelpTip.vue'
import RichPagination from '@/components/RichPagination.vue'

const activeTab = ref<'jobs' | 'logs' | 'monitor'>('jobs')
const tabOptions = [
  { label: '定时任务列表', value: 'jobs' },
  { label: '任务运行日志', value: 'logs' },
  { label: '服务监控与自动恢复', value: 'monitor' }
]
const loading = ref(false)
const jobs = ref<any[]>([])
const jobLogs = ref<any[]>([])
const services = ref<any[]>([])
const runtime = ref<any>({})
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '' })

const jobDialogVisible = ref(false)
const jobForm = reactive<any>({ id: null, jobName: '', jobGroup: 'MONITOR', invokeTarget: 'diskCleanupTask', cronExpression: '0 0 3 * * ?', status: 1, remark: '' })

function fmtTime(v: any) {
  if (!v) return '-'
  return typeof v === 'string' ? v.replace('T', ' ').slice(0, 19) : v
}

async function loadJobs() {
  loading.value = true
  try {
    const res: any = await request.get('/sys/jobs', { params: query })
    jobs.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally { loading.value = false }
}

async function loadJobLogs() {
  loading.value = true
  try {
    const res: any = await request.get('/sys/jobs/logs', { params: query })
    jobLogs.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally { loading.value = false }
}

async function loadMonitor() {
  loading.value = true
  try {
    const res: any = await request.get('/sys/monitor/overview')
    runtime.value = res.data?.runtime || {}
    services.value = res.data?.services || []
  } finally { loading.value = false }
}

function onTabChange() {
  query.pageNum = 1
  if (activeTab.value === 'jobs') loadJobs()
  else if (activeTab.value === 'logs') loadJobLogs()
  else loadMonitor()
}

function search() { query.pageNum = 1; onTabChange() }

function openJobForm(row?: any) {
  if (row) Object.assign(jobForm, row)
  else Object.assign(jobForm, { id: null, jobName: '', jobGroup: 'MONITOR', invokeTarget: 'diskCleanupTask', cronExpression: '0 0 3 * * ?', status: 1, remark: '' })
  jobDialogVisible.value = true
}

async function saveJob() {
  if (jobForm.id) await request.put(`/sys/jobs/${jobForm.id}`, jobForm)
  else await request.post('/sys/jobs', jobForm)
  ElMessage.success('任务保存成功')
  jobDialogVisible.value = false
  loadJobs()
}

async function toggleJob(row: any) {
  const next = row.status === 1 ? 0 : 1
  const res: any = await request.put(`/sys/jobs/${row.id}/status`, { status: next })
  ElMessage.success(res.message)
  loadJobs()
}

async function runJobOnce(row: any) {
  const res: any = await request.post(`/sys/jobs/${row.id}/run`)
  ElMessage.success(res.data?.outputMessage || '执行完成')
  loadJobs()
}

async function delJob(row: any) {
  await ElMessageBox.confirm(`确认删除定时任务「${row.jobName}」吗？`, '删除确认', { type: 'warning', closeOnClickModal: false })
  await request.delete(`/sys/jobs/${row.id}`)
  ElMessage.success('删除成功')
  loadJobs()
}

async function clearJobLogs() {
  await ElMessageBox.confirm('确定要一键清空全部定时任务运行日志吗？', '清空确认', { type: 'warning', closeOnClickModal: false })
  await request.delete('/sys/jobs/logs/clear')
  ElMessage.success('任务运行日志已一键清空')
  loadJobLogs()
}

async function runCheckAll() {
  const res: any = await request.post('/sys/monitor/check-all')
  ElMessage.success(res.message)
  loadMonitor()
}

async function toggleAutoRecover(row: any, val: number) {
  await request.put(`/sys/monitor/${row.id}/auto-recover`, { autoRecover: val })
  ElMessage.success(val === 1 ? '已开启自动启动恢复策略' : '已关闭自动恢复策略')
  loadMonitor()
}

async function simulateFault(row: any) {
  const res: any = await request.post(`/sys/monitor/${row.id}/simulate-fault`)
  ElMessage.success(res.message)
  loadMonitor()
}

async function manualRecover(row: any) {
  const res: any = await request.post(`/sys/monitor/${row.id}/recover`)
  ElMessage.success(res.message)
  loadMonitor()
}

onMounted(loadJobs)
</script>

<style scoped>
.monitor-wrap {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
  overflow: hidden;
}
.runtime-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  flex-shrink: 0;
}
.rt-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  border-radius: 10px;
  padding: 10px 14px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.rt-lbl {
  font-size: 11.5px;
  color: var(--text-muted);
}
.rt-val {
  font-size: 13.5px;
}
</style>
