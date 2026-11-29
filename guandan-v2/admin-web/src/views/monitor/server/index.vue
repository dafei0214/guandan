<template>
  <div class="srv" v-loading="loading">
    <div class="row">
      <div class="gd-card box">
        <div class="bh"><el-icon><Cpu /></el-icon>CPU</div>
        <el-progress type="dashboard" :percentage="s.cpu?.used || 0" :color="color" :width="120" />
        <div class="kv"><span>核心数</span><b>{{ s.cpu?.cores }}</b></div>
        <div class="kv"><span>型号</span><b class="ell" :title="s.cpu?.model">{{ s.cpu?.model }}</b></div>
      </div>
      <div class="gd-card box">
        <div class="bh"><el-icon><Coin /></el-icon>内存</div>
        <el-progress type="dashboard" :percentage="s.mem?.usage || 0" :color="color" :width="120" />
        <div class="kv"><span>总量</span><b>{{ s.mem?.total }} GB</b></div>
        <div class="kv"><span>已用 / 剩余</span><b>{{ s.mem?.used }} / {{ s.mem?.free }} GB</b></div>
      </div>
      <div class="gd-card box">
        <div class="bh"><el-icon><Coffee /></el-icon>JVM</div>
        <el-progress type="dashboard" :percentage="s.jvm?.usage || 0" :color="color" :width="120" />
        <div class="kv"><span>Java 版本</span><b>{{ s.jvm?.version }}</b></div>
        <div class="kv"><span>已用 / 最大</span><b>{{ s.jvm?.used }} / {{ s.jvm?.max }} MB</b></div>
      </div>
      <div class="gd-card box wide">
        <div class="bh"><el-icon><Monitor /></el-icon>服务器信息</div>
        <div class="kv"><span>主机名</span><b>{{ s.sys?.name }}</b></div>
        <div class="kv"><span>IP 地址</span><b>{{ s.sys?.ip }}</b></div>
        <div class="kv"><span>操作系统</span><b class="ell" :title="s.sys?.os">{{ s.sys?.os }}</b></div>
        <div class="kv"><span>系统架构</span><b>{{ s.sys?.arch }}</b></div>
        <div class="kv"><span>启动时间</span><b>{{ s.jvm?.startTime }}</b></div>
        <div class="kv"><span>已运行</span><b>{{ s.jvm?.runTime }}</b></div>
        <div class="kv"><span>项目路径</span><b class="ell" :title="s.sys?.userDir">{{ s.sys?.userDir }}</b></div>
      </div>
    </div>
    <div class="row grow">
      <div class="gd-card panel" style="flex:2.2">
        <div class="ph">服务运行监控与自动启动恢复
          <span>
            <HelpTip :width="400" content="“服务健康检查”定时任务每分钟逐项真实探活 MySQL、Redis、文件存储、定时调度器、磁盘与 JVM；发现异常且该项开启“自动恢复”（参数 sys.monitor.autoRecover 为总开关）时，自动执行恢复动作并复检：重建数据库连接池、重置 Redis 连接（不可达时自动降级为本地缓存）、重建存储桶、重新注册定时任务、清理磁盘、触发 GC。“故障演练”用于验证自愈闭环：调度器为真实演练（停止全部任务后由守护恢复）。进程级自动重启由 Docker restart: always / systemd Restart=always 保障。" />
            <el-button size="small" type="primary" :loading="checking" @click="check" style="margin-left:8px">立即巡检</el-button>
          </span>
        </div>
        <el-table :data="health" size="small" height="100%">
          <el-table-column label="受监控服务" min-width="120"><template #default="{ row }"><el-tooltip :content="row.endpoint" placement="top"><span>{{ row.serviceName }}</span></el-tooltip></template></el-table-column>
          <el-table-column label="状态" min-width="76"><template #default="{ row }"><el-tag :type="ST[row.status]?.[1]" size="small" effect="dark">{{ ST[row.status]?.[0] || row.status }}</el-tag></template></el-table-column>
          <el-table-column prop="healthDetail" label="健康详情与自愈记录" min-width="230" show-overflow-tooltip />
          <el-table-column label="耗时" min-width="56"><template #default="{ row }">{{ row.responseMs }}ms</template></el-table-column>
          <el-table-column label="自动恢复" min-width="74"><template #default="{ row }"><el-switch v-model="row.autoRecover" :active-value="1" :inactive-value="0" size="small" :disabled="!canRecover" @change="v => toggle(row, v)" /></template></el-table-column>
          <el-table-column label="异常/恢复" min-width="76"><template #default="{ row }">{{ row.failCount || 0 }} / {{ row.recoverCount || 0 }}</template></el-table-column>
          <el-table-column label="最近巡检" min-width="132"><template #default="{ row }">{{ row.lastCheckTime }}</template></el-table-column>
          <el-table-column label="运维操作" min-width="120" fixed="right"><template #default="{ row }">
            <el-button v-perm="'monitor:server:recover'" link type="warning" @click="drill(row)">故障演练</el-button>
            <el-button v-perm="'monitor:server:recover'" link type="primary" :disabled="row.status === 'UP'" @click="recover(row)">恢复</el-button>
          </template></el-table-column>
        </el-table>
      </div>
      <div class="gd-card panel">
        <div class="ph">磁盘状态</div>
        <el-table :data="s.disks" size="small" height="100%">
          <el-table-column prop="dir" label="挂载点" min-width="120" show-overflow-tooltip />
          <el-table-column prop="type" label="类型" min-width="70" />
          <el-table-column label="总量/可用" min-width="120"><template #default="{ row }">{{ row.total }} / {{ row.free }} GB</template></el-table-column>
          <el-table-column label="使用率" min-width="140"><template #default="{ row }"><el-progress :percentage="row.usage" :color="color" /></template></el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>
<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { hasPerm } from '@/utils/perm'
import { get, post, put } from '@/api/request'
import HelpTip from '@/components/HelpTip.vue'
const s = ref({}), health = ref([]), loading = ref(false), checking = ref(false)
const color = [{ color: '#34c759', percentage: 60 }, { color: '#ff9500', percentage: 85 }, { color: '#e8453c', percentage: 100 }]
async function load() {
  loading.value = !s.value.cpu
  try {
    const [a, b] = await Promise.all([get('/admin/monitor/server'), get('/admin/monitor/health')])
    s.value = a.data; health.value = b.data
  } finally { loading.value = false }
}
const ST = { UP: ['正常', 'success'], DEGRADED: ['降级运行', 'warning'], DOWN: ['异常', 'danger'] }
const canRecover = hasPerm('monitor:server:recover')
const reloadHealth = async () => { health.value = (await get('/admin/monitor/health')).data }
async function toggle(row, v) { try { const r = await put(`/admin/monitor/health/${row.id}/autoRecover/${v}`); ElMessage.success(r.msg) } catch { row.autoRecover = v ? 0 : 1 } }
async function drill(row) {
  await ElMessageBox.confirm(`将对【${row.serviceName}】执行故障演练${row.serviceCode === 'SCHEDULER' ? '（会真实停止全部定时任务调度）' : ''}，${row.autoRecover ? '守护进程将自动恢复' : '当前未开启自动恢复，需手动恢复'}。是否继续？`, '故障演练', { type: 'warning', closeOnClickModal: false })
  const r = await post(`/admin/monitor/health/${row.id}/drill`); ElMessage({ type: r.data.status === 'DOWN' ? 'warning' : 'success', message: r.msg }); reloadHealth()
}
async function recover(row) { const r = await post(`/admin/monitor/health/${row.id}/recover`); ElMessage({ type: r.data.status === 'DOWN' ? 'error' : 'success', message: r.msg }); reloadHealth() }
async function check() { checking.value = true; try { const r = await post('/admin/monitor/health/check'); ElMessage.success(r.data); health.value = (await get('/admin/monitor/health')).data } finally { checking.value = false } }
let timer
onMounted(() => { load(); timer = setInterval(load, 15000) })
onBeforeUnmount(() => clearInterval(timer))
</script>
<style scoped>
.srv { height: 100%; display: flex; flex-direction: column; gap: 12px; }
.row { display: flex; gap: 12px; } .row.grow { flex: 1; min-height: 0; }
.box { flex: 1; padding: 14px 16px; display: flex; flex-direction: column; align-items: center; min-width: 0; } .box.wide { flex: 1.6; align-items: stretch; }
.bh { align-self: flex-start; font-weight: 600; display: flex; align-items: center; gap: 6px; margin-bottom: 6px; }
.kv { display: flex; justify-content: space-between; width: 100%; font-size: 13px; padding: 4px 0; border-bottom: 1px dashed var(--gd-border); gap: 10px; }
.kv span { color: var(--gd-text-2); flex-shrink: 0; } .kv b { font-weight: 500; } .ell { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.panel { flex: 1; padding: 12px 14px; display: flex; flex-direction: column; min-width: 0; }
.ph { font-weight: 600; margin-bottom: 8px; display: flex; justify-content: space-between; align-items: center; }
</style>
