<template>
  <div class="fis">
    <div class="cards">
      <div v-for="c in list" :key="c.l" class="gd-card st"><div class="l">{{ c.l }}<HelpTip v-if="c.h" :content="c.h" /></div><div class="v">{{ c.v }}</div></div>
    </div>
    <div class="cards">
      <div v-for="c in acts" :key="c.l" class="gd-card st act"><div class="l">{{ c.l }}<HelpTip v-if="c.h" :content="c.h" /></div><div class="v">{{ c.v }}</div></div>
    </div>
    <div class="row">
      <div class="gd-card panel grow">
        <div class="ph">邀请趋势
          <el-radio-group v-model="days" size="small" @change="load"><el-radio-button :value="7">近7天</el-radio-button><el-radio-button :value="30">近30天</el-radio-button><el-radio-button :value="90">近90天</el-radio-button></el-radio-group>
        </div>
        <div ref="chartRef" class="chart" />
      </div>
      <div class="gd-card panel">
        <div class="ph">邀请达人 TOP10</div>
        <el-table :data="data.topInviters" size="small" height="100%">
          <el-table-column type="index" label="排名" width="56" />
          <el-table-column prop="nickname" label="会员" show-overflow-tooltip />
          <el-table-column prop="phone" label="手机号" min-width="110" />
          <el-table-column prop="cnt" label="邀请人数" min-width="80" />
          <el-table-column prop="lastTime" label="最近邀请" min-width="150" />
        </el-table>
      </div>
    </div>
  </div>
</template>
<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { get } from '@/api/request'
import { useAppStore } from '@/store/app'
import HelpTip from '@/components/HelpTip.vue'
const app = useAppStore()
const days = ref(30)
const data = ref({ summary: {}, trend: {}, topInviters: [] })
const chartRef = ref()
let chart
const list = computed(() => {
  const s = data.value.summary
  return [
    { l: '累计邀请注册', v: s.inviteTotal ?? '-' }, { l: '参与邀请人数', v: s.inviters ?? '-' },
    { l: '邀请注册占比', v: (s.invitedRate ?? 0) + '%', h: '通过邀请码注册的会员 / 会员总数' },
    { l: '期间新增邀请', v: s.periodInvites ?? '-' }, { l: '奖励券发放', v: s.couponIssued ?? '-' },
    { l: '奖励券核销率', v: (s.couponUseRate ?? 0) + '%', h: '邀请奖励券中已在基地核销使用的比例' }
  ]
})
const acts = computed(() => {
  const a = data.value.activity || {}
  return [
    { l: '拼团开团数', v: a.teams ?? '-' }, { l: '已成团', v: a.teamsSuccess ?? '-' }, { l: '拼团中', v: a.teamsOpen ?? '-', h: '团长已支付、尚未凑满且未过期的团' },
    { l: '拼团支付订单', v: a.groupPaid ?? '-', h: '含成团订单与未成团已退款订单' }, { l: '限时活动领券', v: a.couponClaimed ?? '-' }, { l: '掼豆兑换券', v: a.beanExchanged ?? '-' }
  ]
})
function render() {
  chart?.dispose()
  chart = echarts.init(chartRef.value)
  const text = app.isDark ? '#c9cdd4' : '#4b5563', grid = app.isDark ? '#2a2e36' : '#eef0f4'
  chart.setOption({
    color: ['#e8453c'], tooltip: { trigger: 'axis' }, grid: { left: 36, right: 16, top: 20, bottom: 26 },
    xAxis: { type: 'category', data: data.value.trend.days, axisLabel: { color: text }, axisLine: { lineStyle: { color: grid } } },
    yAxis: { type: 'value', minInterval: 1, axisLabel: { color: text }, splitLine: { lineStyle: { color: grid } } },
    series: [{ name: '邀请注册', type: 'line', smooth: true, data: data.value.trend.counts, areaStyle: { opacity: 0.15 } }]
  })
}
async function load() { const r = await get('/admin/gd/marketing/stats', { days: days.value }); data.value = r.data; await nextTick(); render() }
const onResize = () => chart?.resize()
onMounted(() => { load(); window.addEventListener('resize', onResize) })
watch(() => app.isDark, render)
onBeforeUnmount(() => { window.removeEventListener('resize', onResize); chart?.dispose() })
</script>
<style scoped>
.fis { height: 100%; display: flex; flex-direction: column; gap: 12px; }
.cards { display: grid; grid-template-columns: repeat(6, 1fr); gap: 12px; }
.st { padding: 16px; } .st.act .v { color: #e8453c; } .st .l { font-size: 13px; color: var(--gd-text-2); } .st .v { font-size: 26px; font-weight: 700; margin-top: 4px; }
.row { flex: 1; min-height: 0; display: flex; gap: 12px; }
.panel { flex: 1; padding: 12px 14px; display: flex; flex-direction: column; min-width: 0; } .panel.grow { flex: 1.6; }
.ph { font-weight: 600; margin-bottom: 8px; display: flex; justify-content: space-between; align-items: center; }
.chart { flex: 1; min-height: 0; }
</style>
