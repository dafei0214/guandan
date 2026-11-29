<template>
  <div class="dash">
    <div class="cards">
      <div v-for="c in cardList" :key="c.label" class="gd-card stat" @click="c.to && $router.push(c.to)" :class="{ clickable: c.to }">
        <div class="icon" :style="{ background: c.color }"><el-icon><component :is="c.icon" /></el-icon></div>
        <div class="info">
          <div class="label">{{ c.label }}<HelpTip v-if="c.help" :content="c.help" /></div>
          <div class="value">{{ c.value }}</div>
          <div class="sub">{{ c.sub }}</div>
        </div>
      </div>
    </div>
    <div class="row">
      <div class="gd-card panel grow2">
        <div class="ph">近7日趋势</div>
        <div ref="trendRef" class="chart" />
      </div>
      <div class="gd-card panel">
        <div class="ph">会员段位分布</div>
        <div ref="rankRef" class="chart" />
      </div>
      <div class="gd-card panel">
        <div class="ph">近30天基地核销 TOP5</div>
        <div class="top-list">
          <div v-for="(b, i) in data.topBases" :key="b.name" class="top-item">
            <span class="no" :class="'n' + i">{{ i + 1 }}</span><span class="nm">{{ b.name }}</span><span class="v">{{ b.value }} 次</span>
          </div>
          <el-empty v-if="!data.topBases?.length" :image-size="60" description="暂无数据" />
        </div>
      </div>
    </div>
    <div class="row">
      <div class="gd-card panel grow2">
        <div class="ph">最新约局<el-link type="primary" :underline="false" @click="$router.push('/match/match')">查看全部</el-link></div>
        <el-table :data="data.latestMatches" size="small" height="100%">
          <el-table-column prop="title" label="标题" min-width="130" show-overflow-tooltip />
          <el-table-column prop="baseName" label="基地" min-width="150" show-overflow-tooltip />
          <el-table-column prop="startTime" label="开局时间" min-width="140" />
          <el-table-column label="人数" min-width="60"><template #default="{ row }">{{ row.joinedCount }}/{{ row.maxPlayers }}</template></el-table-column>
          <el-table-column label="状态" min-width="80"><template #default="{ row }"><DictTag type="gd_match_status" :value="row.status" /></template></el-table-column>
        </el-table>
      </div>
      <div class="gd-card panel">
        <div class="ph">待审核入驻申请<el-link type="primary" :underline="false" @click="$router.push('/base/baseApply')">去审核</el-link></div>
        <div class="todo">
          <div v-for="a in data.todoApplies" :key="a.id" class="todo-item" @click="$router.push('/base/baseApply')">
            <div class="t">{{ a.baseName }}</div>
            <div class="s">{{ a.memberName }} · {{ a.city }} · {{ a.createTime?.slice(5, 16) }}</div>
          </div>
          <el-empty v-if="!data.todoApplies?.length" :image-size="60" description="暂无待审核" />
        </div>
      </div>
      <div class="gd-card panel">
        <div class="ph">服务守护与定时任务<el-link type="primary" :underline="false" @click="$router.push('/monitor/server')">监控详情</el-link></div>
        <div class="svc">
          <div v-for="s in data.services" :key="s.name" class="svc-item" :title="s.detail">
            <span class="dot" :class="s.status" /><span class="nm">{{ s.name }}</span>
            <span class="v">{{ SVC[s.status] || s.status }}<template v-if="s.recoverCount"> · 恢复 {{ s.recoverCount }}</template></span>
          </div>
          <div class="jobs">
            <div><b>{{ data.jobs?.running ?? 0 }}/{{ data.jobs?.total ?? 0 }}</b><span>调度中任务</span></div>
            <div><b>{{ data.jobs?.runToday ?? 0 }}</b><span>今日执行</span></div>
            <div><b :class="{ err: data.jobs?.failToday }">{{ data.jobs?.failToday ?? 0 }}</b><span>今日失败</span></div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { get } from '@/api/request'
import { useAppStore } from '@/store/app'
import DictTag from '@/components/DictTag.vue'
import HelpTip from '@/components/HelpTip.vue'

const app = useAppStore()
const data = ref({ cards: {}, trend: {}, rankDist: [], cardDist: [] })
const trendRef = ref(), rankRef = ref()
const SVC = { UP: '正常', DEGRADED: '降级', DOWN: '异常' }
let charts = []
const cardList = computed(() => {
  const c = data.value.cards || {}
  return [
    { label: '会员总数', value: c.memberTotal ?? '-', sub: `今日新增 ${c.memberToday ?? 0}`, icon: 'User', color: 'linear-gradient(135deg,#ff7a6b,#e8453c)', to: '/member/member' },
    { label: '营业基地', value: c.baseTotal ?? '-', sub: `待审核入驻 ${c.applyPending ?? 0}`, icon: 'Shop', color: 'linear-gradient(135deg,#5ac8fa,#007aff)', to: '/base/base' },
    { label: '招募中约局', value: c.matchRecruiting ?? '-', sub: `今日发起 ${c.matchToday ?? 0}`, icon: 'ChatDotRound', color: 'linear-gradient(135deg,#34c759,#30b0c7)', to: '/match/match' },
    { label: '进行/报名中赛事', value: c.eventOpen ?? '-', sub: '含报名中与进行中', icon: 'Trophy', color: 'linear-gradient(135deg,#ffcc00,#ff9500)', to: '/event/event' },
    { label: '今日核销', value: c.verifyToday ?? '-', sub: '扫码 + 后台扣次', icon: 'Finished', color: 'linear-gradient(135deg,#af52de,#5856d6)', to: '/member/verifyRecord' },
    { label: '本月开卡', value: c.cardMonthCount ?? '-', sub: `销售额 ¥${Number(c.cardMonthAmount || 0).toFixed(0)}`, icon: 'CreditCard', color: 'linear-gradient(135deg,#ff9f0a,#ff375f)', to: '/member/cardOrder', help: '会员卡仅用于兑换场地免费次数' },
    { label: '未处理异常', value: c.errorUnhandled ?? '-', sub: '系统运行监控', icon: 'Warning', color: 'linear-gradient(135deg,#8e8e93,#636366)', to: '/log/error' }
  ]
})

function render() {
  charts.forEach(c => c.dispose())
  charts = []
  const dark = app.isDark
  const text = dark ? '#c9cdd4' : '#4b5563'
  const grid = dark ? '#2a2e36' : '#eef0f4'
  const t = data.value.trend || {}
  const c1 = echarts.init(trendRef.value)
  c1.setOption({
    color: ['#e8453c', '#007aff', '#34c759'], tooltip: { trigger: 'axis' },
    legend: { top: 0, right: 0, textStyle: { color: text }, itemWidth: 12, itemHeight: 8 },
    grid: { left: 30, right: 10, top: 30, bottom: 22 },
    xAxis: { type: 'category', data: t.days, axisLabel: { color: text }, axisLine: { lineStyle: { color: grid } } },
    yAxis: { type: 'value', minInterval: 1, axisLabel: { color: text }, splitLine: { lineStyle: { color: grid } } },
    series: [
      { name: '新增会员', type: 'line', smooth: true, data: t.members, areaStyle: { opacity: 0.12 } },
      { name: '发起约局', type: 'bar', barWidth: 10, data: t.matches, itemStyle: { borderRadius: [3, 3, 0, 0] } },
      { name: '核销次数', type: 'line', smooth: true, data: t.verifies }
    ]
  })
  const pie = (el, d) => {
    const c = echarts.init(el)
    c.setOption({
      color: ['#e8453c', '#ff9500', '#ffcc00', '#34c759', '#30b0c7', '#007aff', '#5856d6', '#af52de'],
      tooltip: { trigger: 'item', formatter: '{b}：{c}（{d}%）' },
      legend: { type: 'scroll', bottom: 0, textStyle: { color: text }, itemWidth: 10, itemHeight: 10 },
      series: [{ type: 'pie', radius: ['42%', '68%'], center: ['50%', '44%'], itemStyle: { borderRadius: 4, borderColor: dark ? '#181b21' : '#fff', borderWidth: 2 }, label: { show: false }, data: d }]
    })
    return c
  }
  charts.push(c1, pie(rankRef.value, data.value.rankDist))
}
const onResize = () => charts.forEach(c => c.resize())
onMounted(async () => {
  const r = await get('/admin/gd/dashboard')
  data.value = r.data
  await nextTick()
  render()
  window.addEventListener('resize', onResize)
})
watch(() => app.isDark, () => nextTick(render))
onBeforeUnmount(() => { window.removeEventListener('resize', onResize); charts.forEach(c => c.dispose()) })
</script>

<style scoped>
.dash { height: 100%; display: flex; flex-direction: column; gap: 12px; min-height: 0; }
.cards { display: grid; grid-template-columns: repeat(7, minmax(0, 1fr)); gap: 12px; flex-shrink: 0; }
.stat { display: flex; align-items: center; gap: 12px; padding: 14px; }
.stat.clickable { cursor: pointer; transition: transform .15s; }
.stat.clickable:hover { transform: translateY(-2px); }
.icon { width: 44px; height: 44px; border-radius: 12px; display: flex; align-items: center; justify-content: center; color: #fff; font-size: 22px; flex-shrink: 0; }
.info { min-width: 0; }
.label { font-size: 12px; color: var(--gd-text-2); white-space: nowrap; }
.value { font-size: 24px; font-weight: 700; line-height: 1.3; }
.sub { font-size: 12px; color: var(--gd-text-2); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.row { flex: 1; min-height: 0; display: flex; gap: 12px; }
.panel { flex: 1; min-width: 0; padding: 12px 14px; display: flex; flex-direction: column; }
.panel.grow2 { flex: 2; }
.ph { font-weight: 600; margin-bottom: 8px; display: flex; justify-content: space-between; align-items: center; }
.chart { flex: 1; min-height: 0; }
.top-list, .todo { flex: 1; overflow: hidden; }
.top-item { display: flex; align-items: center; gap: 10px; padding: 9px 0; border-bottom: 1px dashed var(--gd-border); }
.top-item .no { width: 22px; height: 22px; border-radius: 6px; background: var(--el-fill-color); display: flex; align-items: center; justify-content: center; font-size: 12px; font-weight: 700; }
.top-item .n0 { background: #e8453c; color: #fff; } .top-item .n1 { background: #ff9500; color: #fff; } .top-item .n2 { background: #ffcc00; color: #fff; }
.top-item .nm { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.top-item .v { color: var(--gd-text-2); font-size: 13px; }
.todo-item { padding: 8px 10px; border-radius: 8px; background: var(--el-fill-color-light); margin-bottom: 8px; cursor: pointer; }
.todo-item .t { font-weight: 600; }
.todo-item .s { font-size: 12px; color: var(--gd-text-2); margin-top: 2px; }
.svc { flex: 1; overflow: hidden; display: flex; flex-direction: column; }
.svc-item { display: flex; align-items: center; gap: 8px; padding: 6px 0; border-bottom: 1px dashed var(--gd-border); font-size: 13px; }
.svc-item .dot { width: 8px; height: 8px; border-radius: 50%; background: #8e8e93; }
.svc-item .dot.UP { background: #34c759; } .svc-item .dot.DEGRADED { background: #ff9500; } .svc-item .dot.DOWN { background: #ff3b30; }
.svc-item .nm { flex: 1; } .svc-item .v { color: var(--gd-text-2); font-size: 12px; }
.jobs { margin-top: auto; display: grid; grid-template-columns: repeat(3, 1fr); gap: 6px; padding-top: 8px; text-align: center; }
.jobs div { background: var(--el-fill-color-light); border-radius: 8px; padding: 6px 0; display: flex; flex-direction: column; }
.jobs b { font-size: 16px; } .jobs b.err { color: #ff3b30; } .jobs span { font-size: 11px; color: var(--gd-text-2); }
</style>
