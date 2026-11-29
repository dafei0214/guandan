<template>
  <div class="dashboard-grid">
    <!-- 顶部 4 张核心 KPI 卡片 -->
    <div class="kpi-row">
      <div class="kpi-card">
        <div class="kpi-top">
          <span class="kpi-label">官方合作基地</span>
          <HelpTip content="包含当前正常营业的官方合作竞技基地数，以及等待运营审核的基地入驻申请数。" :width="240" />
        </div>
        <div class="kpi-val tabular-num">{{ kpi.baseCount || 0 }} <span class="unit">家</span></div>
        <div class="kpi-sub">待审基地入驻：<b class="warn-txt">{{ kpi.pendingApplyCount || 0 }}</b> 家</div>
      </div>

      <div class="kpi-card">
        <div class="kpi-top">
          <span class="kpi-label">在籍竞技选手</span>
          <el-tag size="small" type="success" effect="light">纯绿色合规</el-tag>
        </div>
        <div class="kpi-val tabular-num">{{ kpi.playerCount || 0 }} <span class="unit">人</span></div>
        <div class="kpi-sub">985年卡 <b>{{ kpi.card985Count || 0 }}</b> · 211季卡 <b>{{ kpi.card211Count || 0 }}</b></div>
      </div>

      <div class="kpi-card">
        <div class="kpi-top">
          <span class="kpi-label">约搭子与基地核销</span>
          <el-tag size="small" type="primary" effect="light">核心活跃</el-tag>
        </div>
        <div class="kpi-val tabular-num">{{ kpi.matchCount || 0 }} <span class="unit">场</span></div>
        <div class="kpi-sub">已满员通知 <b>{{ kpi.fullMatchCount || 0 }}</b> 场 · 核销 <b>{{ kpi.verifyCount || 0 }}</b> 次</div>
      </div>

      <div class="kpi-card">
        <div class="kpi-top">
          <span class="kpi-label">赛事课程与裂变</span>
          <el-tag size="small" :type="kpi.unresolvedErrorCount > 0 ? 'warning' : 'success'" effect="light">
            {{ kpi.unresolvedErrorCount > 0 ? `${kpi.unresolvedErrorCount} 待处理异常` : '运行健康' }}
          </el-tag>
        </div>
        <div class="kpi-val tabular-num">{{ (kpi.tournamentCount || 0) + (kpi.courseCount || 0) }} <span class="unit">项</span></div>
        <div class="kpi-sub">邀请裂变转化 <b>{{ kpi.inviteCount || 0 }}</b> 对（双边发券）</div>
      </div>
    </div>

    <!-- 中部双图表区（自适应高度） -->
    <div class="chart-row">
      <div class="panel-card">
        <div class="panel-head">
          <span class="panel-title">近 7 日约搭子场次 & 基地次卡核销趋势</span>
          <HelpTip content="统计近7日平台发起的线下约局场次与合作基地扫码/后台核销免费次数走势。" :width="260" />
        </div>
        <div ref="trendChartEl" class="chart-box"></div>
      </div>

      <div class="panel-card">
        <div class="panel-head">
          <span class="panel-title">在籍选手竞技段位分布</span>
          <span class="panel-extra">全员绿码段位体系</span>
        </div>
        <div ref="pieChartEl" class="chart-box"></div>
      </div>
    </div>

    <!-- 底部三栏单屏动态面板 -->
    <div class="bottom-row">
      <div class="panel-card">
        <div class="panel-head">
          <span class="panel-title">待审核基地入驻申请</span>
          <el-button link type="primary" size="small" @click="router.push('/base-applies')">去审核 ›</el-button>
        </div>
        <div class="mini-list">
          <div v-for="ap in pendingApplies" :key="ap.id" class="mini-row" @click="router.push('/base-applies')">
            <span class="mini-name">{{ ap.baseName }}</span>
            <span class="mini-meta">{{ ap.city }} · {{ ap.tableCount }}桌</span>
            <el-tag size="small" type="warning">待审</el-tag>
          </div>
          <div v-if="pendingApplies.length === 0" class="empty-txt">暂无待审核入驻申请</div>
        </div>
      </div>

      <div class="panel-card">
        <div class="panel-head">
          <span class="panel-title">最新约搭子动态</span>
          <el-button link type="primary" size="small" @click="router.push('/matches')">管理 ›</el-button>
        </div>
        <div class="mini-list">
          <div v-for="m in recentMatches" :key="m.id" class="mini-row" @click="router.push('/matches')">
            <span class="mini-name">{{ m.title }}</span>
            <span class="mini-meta tabular-num">{{ m.currentPlayers }}/{{ m.maxPlayers }}人</span>
            <el-tag size="small" :type="m.status === 1 ? 'success' : 'primary'">
              {{ m.status === 1 ? '已满员' : '招募中' }}
            </el-tag>
          </div>
        </div>
      </div>

      <div class="panel-card">
        <div class="panel-head">
          <span class="panel-title">核心服务运行与自动恢复守护</span>
          <el-button link type="primary" size="small" @click="router.push('/sys/jobs')">监控 ›</el-button>
        </div>
        <div class="mini-list">
          <div v-for="s in services.slice(0, 5)" :key="s.id" class="mini-row" @click="router.push('/sys/jobs')">
            <span class="mini-name">{{ s.serviceName }}</span>
            <span class="mini-meta tabular-num">自愈 {{ s.recoverCount }} 次</span>
            <el-tag size="small" :type="s.status === 'UP' ? 'success' : 'danger'">{{ s.status }}</el-tag>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import request from '@/utils/request'
import { useThemeStore } from '@/stores/theme'
import HelpTip from '@/components/HelpTip.vue'

const router = useRouter()
const theme = useThemeStore()

const kpi = ref<any>({})
const pendingApplies = ref<any[]>([])
const recentMatches = ref<any[]>([])
const services = ref<any[]>([])
const trendData = ref<any>({ dates: [], matches: [], verifies: [] })
const danDist = ref<any[]>([])

const trendChartEl = ref<HTMLElement>()
const pieChartEl = ref<HTMLElement>()
let trendChart: echarts.ECharts | null = null
let pieChart: echarts.ECharts | null = null

function renderCharts() {
  const dark = theme.isDark
  const textColor = dark ? '#94a3b8' : '#4e5969'
  const gridColor = dark ? '#263145' : '#e5e8ef'

  if (trendChartEl.value) {
    if (!trendChart) trendChart = echarts.init(trendChartEl.value)
    trendChart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { top: 0, right: 8, textStyle: { color: textColor, fontSize: 11 } },
      grid: { top: 28, left: 36, right: 16, bottom: 22 },
      xAxis: { type: 'category', data: trendData.value.dates, axisLabel: { color: textColor, fontSize: 11 } },
      yAxis: { type: 'value', axisLabel: { color: textColor, fontSize: 11 }, splitLine: { lineStyle: { color: gridColor } } },
      series: [
        { name: '约局场次', type: 'bar', barWidth: 16, itemStyle: { borderRadius: [4, 4, 0, 0], color: '#3b82f6' }, data: trendData.value.matches },
        { name: '基地核销', type: 'line', smooth: true, itemStyle: { color: '#10b981' }, areaStyle: { color: 'rgba(16,185,129,0.14)' }, data: trendData.value.verifies }
      ]
    })
  }

  if (pieChartEl.value) {
    if (!pieChart) pieChart = echarts.init(pieChartEl.value)
    pieChart.setOption({
      tooltip: { trigger: 'item', formatter: '{b}: {c}人 ({d}%)' },
      legend: { bottom: 0, textStyle: { color: textColor, fontSize: 11 } },
      color: ['#60a5fa', '#3b82f6', '#10b981', '#f59e0b'],
      series: [{
        type: 'pie',
        radius: ['46%', '72%'],
        center: ['50%', '44%'],
        label: { show: false },
        data: danDist.value
      }]
    })
  }
}

function handleResize() {
  trendChart?.resize()
  pieChart?.resize()
}

watch(() => theme.isDark, () => nextTick(renderCharts))

onMounted(async () => {
  const res: any = await request.get('/biz/dashboard')
  const d = res.data || {}
  kpi.value = d.kpi || {}
  trendData.value = d.trend || { dates: [], matches: [], verifies: [] }
  danDist.value = d.danDist || []
  pendingApplies.value = d.pendingApplies || []
  recentMatches.value = d.recentMatches || []
  services.value = d.services || []
  await nextTick()
  renderCharts()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  pieChart?.dispose()
})
</script>

<style scoped>
/* 工作台严格单屏展示，杜绝横向与竖向滚动条 */
.dashboard-grid {
  width: 100%;
  height: 100%;
  display: grid;
  grid-template-rows: 96px minmax(0, 1.15fr) minmax(0, 1fr);
  gap: 10px;
  overflow: hidden;
}
.kpi-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}
.kpi-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  border-radius: 10px;
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  box-shadow: var(--shadow-card);
}
.kpi-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.kpi-label {
  font-size: 12px;
  color: var(--text-muted);
  font-weight: 600;
}
.kpi-val {
  font-size: 24px;
  font-weight: 800;
  line-height: 1.1;
}
.kpi-val .unit {
  font-size: 12px;
  font-weight: 500;
  color: var(--text-muted);
}
.kpi-sub {
  font-size: 11.5px;
  color: var(--text-secondary);
}
.warn-txt {
  color: #f59e0b;
}

.chart-row {
  display: grid;
  grid-template-columns: 1.55fr 1fr;
  gap: 10px;
  min-height: 0;
}
.bottom-row {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  min-height: 0;
}
.panel-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  border-radius: 10px;
  padding: 10px 14px;
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
  box-shadow: var(--shadow-card);
}
.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
  flex-shrink: 0;
}
.panel-title {
  font-size: 13px;
  font-weight: 700;
}
.panel-extra {
  font-size: 11px;
  color: var(--text-muted);
}
.chart-box {
  flex: 1;
  min-height: 0;
  width: 100%;
}
.mini-list {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  justify-content: space-around;
  overflow: hidden;
}
.mini-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 5px 8px;
  border-radius: 7px;
  background: var(--bg-elevated);
  cursor: pointer;
  font-size: 12px;
}
.mini-row:hover {
  background: var(--brand-soft);
}
.mini-name {
  flex: 1;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  font-weight: 500;
}
.mini-meta {
  font-size: 11px;
  color: var(--text-muted);
  flex-shrink: 0;
}
.empty-txt {
  text-align: center;
  color: var(--text-muted);
  font-size: 12px;
  padding: 20px 0;
}
</style>
