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
      <div class="gd-card panel">
        <div class="ph">组件健康状态
          <span>
            <HelpTip :width="360" content="由“服务健康检查”定时任务每分钟检测：MySQL、Redis、文件存储(MinIO)、定时调度器、JVM内存。发现存储桶缺失会自动重建、任务调度中断会自动恢复；进程级的自动重启由部署脚本（systemd Restart=always / Docker restart: always）保障。" />
            <el-button size="small" type="primary" :loading="checking" @click="check" style="margin-left:8px">立即检查</el-button>
          </span>
        </div>
        <el-table :data="health" size="small" height="100%">
          <el-table-column prop="name" label="组件" min-width="140" />
          <el-table-column label="状态" min-width="80"><template #default="{ row }"><el-tag :type="row.up ? 'success' : 'danger'" size="small" effect="dark">{{ row.up ? '正常' : '异常' }}</el-tag></template></el-table-column>
          <el-table-column prop="message" label="说明" min-width="200" show-overflow-tooltip />
          <el-table-column prop="recoverCount" label="自动恢复次数" min-width="100" />
          <el-table-column prop="failCount" label="异常次数" min-width="80" />
          <el-table-column prop="lastCheck" label="最近检查" min-width="150" />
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
import { ElMessage } from 'element-plus'
import { get, post } from '@/api/request'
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
