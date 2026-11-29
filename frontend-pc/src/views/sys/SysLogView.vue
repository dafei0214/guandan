<template>
  <div class="single-screen-page">
    <!-- 顶部Tab + 异常运行健康状态条 + 一键清空 & 导出 -->
    <div class="filter-bar">
      <div class="filter-left">
        <el-segmented v-model="activeTab" :options="tabOptions" @change="onTabChange" />
        <el-input
          v-model="query.keyword"
          placeholder="账号 / 模块 / 描述 / IP"
          clearable
          style="width: 185px"
          @keyup.enter="search"
        />
        <el-select v-if="activeTab !== 'error'" v-model="query.status" placeholder="状态" clearable style="width: 96px" @change="search">
          <el-option :value="1" label="成功/正常" />
          <el-option :value="0" label="失败/异常" />
        </el-select>
        <el-select v-else v-model="query.resolved" placeholder="处理状态" clearable style="width: 105px" @change="search">
          <el-option :value="0" label="待处理" />
          <el-option :value="1" label="已处理" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <HelpTip
          title="日志与系统监控说明"
          content="集成登录日志、操作日志与异常监控日志，支持按字段排序、点击记录查看完整详情/堆栈、管理员一键清空及Excel导出。异常日志实时监测系统运行健康度。"
          :width="310"
        />
      </div>

      <div class="filter-right">
        <el-tag v-if="activeTab === 'error'" :type="errStats.unresolved > 0 ? 'warning' : 'success'" effect="light">
          运行状态：{{ errStats.healthLevel || '健康' }}（待处理 {{ errStats.unresolved || 0 }} / 今日 {{ errStats.today || 0 }}）
        </el-tag>
        <el-button v-perm="'sys:log:export'" @click="exportCurrent"><el-icon><Download /></el-icon>导出Excel</el-button>
        <el-button v-perm="'sys:log:clear'" type="danger" plain @click="clearCurrent"><el-icon><Delete /></el-icon>一键清空</el-button>
      </div>
    </div>

    <div class="table-panel">
      <div class="table-holder">
        <!-- 登录日志 -->
        <el-table v-if="activeTab === 'login'" v-loading="loading" :data="rows" height="100%" stripe border @sort-change="onSortChange">
          <el-table-column prop="id" label="ID" width="70" sortable="custom" align="center">
            <template #default="{ row }"><span class="clickable-link" @click="openDetail(row)">{{ row.id }}</span></template>
          </el-table-column>
          <el-table-column prop="username" label="登录账号" min-width="110" sortable="custom">
            <template #default="{ row }"><span class="clickable-link" @click="openDetail(row)">{{ row.username }}</span></template>
          </el-table-column>
          <el-table-column prop="ipAddr" label="登录IP" min-width="115" show-overflow-tooltip />
          <el-table-column prop="location" label="归属地" min-width="115" show-overflow-tooltip />
          <el-table-column prop="browser" label="浏览器" min-width="115" show-overflow-tooltip />
          <el-table-column prop="os" label="操作系统" min-width="95" show-overflow-tooltip />
          <el-table-column prop="status" label="结果" width="76" sortable="custom" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '成功' : '失败' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="message" label="友好提示信息" min-width="210" show-overflow-tooltip />
          <el-table-column prop="createTime" label="登录时间" width="152" sortable="custom">
            <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
          </el-table-column>
        </el-table>

        <!-- 操作日志 -->
        <el-table v-else-if="activeTab === 'oper'" v-loading="loading" :data="rows" height="100%" stripe border @sort-change="onSortChange">
          <el-table-column prop="id" label="ID" width="70" sortable="custom" align="center">
            <template #default="{ row }"><span class="clickable-link" @click="openDetail(row)">{{ row.id }}</span></template>
          </el-table-column>
          <el-table-column prop="module" label="所属模块" min-width="105" sortable="custom">
            <template #default="{ row }"><span class="clickable-link" @click="openDetail(row)">{{ row.module }}</span></template>
          </el-table-column>
          <el-table-column prop="businessType" label="操作类型" width="90" align="center">
            <template #default="{ row }"><el-tag size="small" effect="light">{{ row.businessType }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="operName" label="操作人" min-width="95" sortable="custom" />
          <el-table-column prop="summary" label="友好业务描述" min-width="230" show-overflow-tooltip />
          <el-table-column prop="requestUrl" label="请求接口" min-width="160" show-overflow-tooltip />
          <el-table-column prop="costMs" label="耗时" width="76" sortable="custom" align="center">
            <template #default="{ row }">{{ row.costMs }}ms</template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="72" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '正常' : '异常' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="操作时间" width="152" sortable="custom">
            <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
          </el-table-column>
        </el-table>

        <!-- 异常日志（系统运行监控） -->
        <el-table v-else v-loading="loading" :data="rows" height="100%" stripe border @sort-change="onSortChange">
          <el-table-column prop="id" label="ID" width="68" sortable="custom" align="center">
            <template #default="{ row }"><span class="clickable-link" @click="openDetail(row)">{{ row.id }}</span></template>
          </el-table-column>
          <el-table-column prop="module" label="异常来源" min-width="110">
            <template #default="{ row }"><span class="clickable-link" @click="openDetail(row)">{{ row.module }}</span></template>
          </el-table-column>
          <el-table-column prop="severity" label="级别" width="84" sortable="custom" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="row.severity === 'WARN' ? 'warning' : 'danger'">{{ row.severity }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="exceptionType" label="异常类型" min-width="155" show-overflow-tooltip />
          <el-table-column prop="errorSummary" label="友好异常摘要" min-width="230" show-overflow-tooltip />
          <el-table-column prop="resolved" label="处理状态" width="88" sortable="custom" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="row.resolved === 1 ? 'success' : 'warning'">{{ row.resolved === 1 ? '已处理' : '待处理' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="发生时间" width="150" sortable="custom">
            <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="128" align="center" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="openDetail(row)">堆栈详情</el-button>
              <el-button v-if="row.resolved === 0" link type="success" size="small" @click="resolveErr(row.id)">标记已处理</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <RichPagination v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" :total="total" @change="loadData" />
    </div>

    <!-- 日志详情弹窗（含异常堆栈） -->
    <el-dialog v-model="detailVisible" title="日志完整详情" width="880px" :close-on-click-modal="false" class="wide-dialog">
      <div class="detail-grid" v-if="detailRow">
        <div v-for="(val, key) in visibleDetailEntries" :key="key" class="detail-item" :class="{ full: key === 'stackTrace' || key === 'requestParams' || key === 'errorSummary' || key === 'summary' }">
          <span class="detail-label">{{ key }}</span>
          <span class="detail-val">
            <pre v-if="key === 'stackTrace'" class="stack-pre">{{ val }}</pre>
            <span v-else>{{ fmtTime(val) }}</span>
          </span>
        </div>
      </div>
      <template #footer><el-button type="primary" @click="detailVisible = false">关闭</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request, { downloadFile } from '@/utils/request'
import HelpTip from '@/components/HelpTip.vue'
import RichPagination from '@/components/RichPagination.vue'

const activeTab = ref<'login' | 'oper' | 'error'>('login')
const tabOptions = [
  { label: '登录日志', value: 'login' },
  { label: '操作日志', value: 'oper' },
  { label: '异常监控日志', value: 'error' }
]
const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const errStats = ref<any>({})
const detailVisible = ref(false)
const detailRow = ref<any>(null)

const query = reactive<any>({
  pageNum: 1, pageSize: 10, keyword: '', status: undefined, resolved: undefined, sortField: 'createTime', sortOrder: 'desc'
})

const visibleDetailEntries = computed(() => detailRow.value || {})

function fmtTime(v: any) {
  if (typeof v === 'string' && /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}/.test(v)) return v.replace('T', ' ').slice(0, 19)
  return v ?? '-'
}

async function loadData() {
  loading.value = true
  try {
    const params: any = { pageNum: query.pageNum, pageSize: query.pageSize, sortField: query.sortField, sortOrder: query.sortOrder }
    if (query.keyword) params.keyword = query.keyword
    if (activeTab.value === 'error' && query.resolved !== undefined) params.resolved = query.resolved
    if (activeTab.value !== 'error' && query.status !== undefined) params.status = query.status
    const res: any = await request.get(`/sys/logs/${activeTab.value}`, { params })
    rows.value = res.data?.records || []
    total.value = res.data?.total || 0
    if (activeTab.value === 'error') {
      const st: any = await request.get('/sys/logs/error/stats')
      errStats.value = st.data || {}
    }
  } finally {
    loading.value = false
  }
}

function onTabChange() {
  query.pageNum = 1
  query.status = undefined
  query.resolved = undefined
  loadData()
}
function search() { query.pageNum = 1; loadData() }
function reset() { query.keyword = ''; query.status = undefined; query.resolved = undefined; query.pageNum = 1; loadData() }
function onSortChange({ prop, order }: any) {
  query.sortField = order ? prop : 'createTime'
  query.sortOrder = order === 'ascending' ? 'asc' : 'desc'
  loadData()
}
function openDetail(row: any) { detailRow.value = row; detailVisible.value = true }

async function resolveErr(id: number) {
  await request.put(`/sys/logs/error/${id}/resolve`)
  ElMessage.success('已标记为已处理')
  loadData()
}

async function clearCurrent() {
  const names = { login: '登录日志', oper: '操作日志', error: '异常监控日志' }
  await ElMessageBox.confirm(`确定要一键清空全部「${names[activeTab.value]}」吗？此操作不可撤销。`, '一键清空确认', {
    type: 'warning', closeOnClickModal: false
  })
  await request.delete(`/sys/logs/${activeTab.value}/clear`)
  ElMessage.success(`${names[activeTab.value]}已一键清空`)
  loadData()
}

function exportCurrent() {
  const names = { login: '系统登录日志.xlsx', oper: '系统操作日志.xlsx', error: '系统异常监控日志.xlsx' }
  downloadFile(`/sys/logs/${activeTab.value}/export`, names[activeTab.value])
}

onMounted(loadData)
</script>

<style scoped>
.stack-pre {
  white-space: pre-wrap;
  word-break: break-all;
  font-size: 11.5px;
  font-family: Consolas, monospace;
  line-height: 1.5;
  max-height: 220px;
  overflow-y: auto;
}
</style>
