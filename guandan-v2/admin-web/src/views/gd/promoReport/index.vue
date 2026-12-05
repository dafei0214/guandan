<template>
  <div class="rep-page" v-loading="loading">
    <div class="head-bar">
      <div class="title">推广转化与成本报表 <el-tag size="small" type="danger" effect="plain">奖励币种：掼豆（两级封顶）</el-tag></div>
      <el-button size="small" type="primary" plain icon="Refresh" @click="load">刷新数据</el-button>
    </div>

    <div class="kpis" v-if="d">
      <div class="kpi"><span>推广注册占比</span><b>{{ d.promoSharePct }}%</b><small>{{ d.promoMembers }} / {{ d.totalMembers }} 人</small></div>
      <div class="kpi"><span>在营代理总数</span><b class="b">{{ d.activeAgents }}</b><small>一级城市 + 二级区县</small></div>
      <div class="kpi"><span>已入账掼豆</span><b class="g">{{ d.settledBeans }}</b><small>含注册与到期消费</small></div>
      <div class="kpi"><span>待入账掼豆</span><b class="o">{{ d.pendingBeans }}</b><small>7天锁定期内</small></div>
      <div class="kpi"><span>已冲回 / 待处理风控</span><b class="r">{{ d.reversedBeans }} / {{ d.riskUnhandled }}</b><small>退款冲回豆 / 风控件</small></div>
    </div>

    <div class="grid2" v-if="d">
      <div class="panel">
        <div class="pt">分享转化漏斗</div>
        <div class="funnel">
          <div v-for="(f, i) in d.funnel" :key="f.step" class="frow">
            <span class="fl">{{ f.step }}</span>
            <div class="ftrack"><div class="fbar" :style="{ width: barPct(f.count) + '%', background: FCOLORS[i] }">{{ f.count }}</div></div>
            <span class="fp">{{ i === 0 ? '100%' : convPct(f.count, d.funnel[0].count) }}</span>
          </div>
        </div>
        <div class="pt" style="margin-top:12px">按受益角色发放掼豆</div>
        <div class="roles">
          <div v-for="r in d.byRole" :key="r.role" class="rcell"><span>{{ r.role }}</span><b>{{ r.beans }}</b></div>
        </div>
      </div>

      <div class="panel">
        <div class="pt">代理业绩排行</div>
        <el-table :data="d.agentRank" size="small" border height="210">
          <el-table-column prop="nickname" label="代理昵称" min-width="92" show-overflow-tooltip />
          <el-table-column label="层级" width="66" align="center">
            <template #default="{ row }"><el-tag :type="row.level === 1 ? 'danger' : 'primary'" size="small">{{ row.level === 1 ? '一级' : '二级' }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="region" label="负责区域" min-width="110" show-overflow-tooltip />
          <el-table-column prop="teamCount" label="会员" width="62" align="right" />
          <el-table-column prop="firstCount" label="首单" width="62" align="right" />
          <el-table-column prop="beans" label="累计获豆" width="80" align="right" />
        </el-table>
      </div>
    </div>

    <div class="grid2" v-if="d">
      <div class="panel">
        <div class="pt">城市区域排行</div>
        <el-table :data="d.cityRank" size="small" border height="190">
          <el-table-column prop="city" label="城市" min-width="100" />
          <el-table-column prop="members" label="归属会员" width="90" align="right" />
          <el-table-column prop="firstOrders" label="首单人数" width="90" align="right" />
          <el-table-column prop="beans" label="代理获豆" width="90" align="right" />
        </el-table>
      </div>
      <div class="panel">
        <div class="pt">推广渠道效果 TOP 10</div>
        <el-table :data="d.channelRank" size="small" border height="190">
          <el-table-column prop="code" label="渠道码" width="102" />
          <el-table-column prop="name" label="渠道名称" min-width="130" show-overflow-tooltip />
          <el-table-column prop="visitCount" label="打开" width="64" align="right" />
          <el-table-column prop="regCount" label="注册" width="64" align="right" />
          <el-table-column prop="orderCount" label="首单" width="64" align="right" />
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { get } from '@/api/request'

const FCOLORS = ['#007aff', '#5856d6', '#ff9500', '#34c759']
const d = ref(null), loading = ref(false)
const barPct = c => {
  const max = Math.max(1, ...(d.value?.funnel || []).map(x => x.count || 0))
  return Math.max(12, Math.round((c || 0) * 100 / max))
}
const convPct = (a, b) => (!b ? '0%' : (Math.round(a * 1000 / b) / 10) + '%')

async function load() {
  loading.value = true
  try { d.value = (await get('/admin/gd/promoReport/summary')).data } finally { loading.value = false }
}
onMounted(load)
</script>
<style scoped>
.rep-page { display: flex; flex-direction: column; gap: 10px; height: 100%; overflow: hidden; }
.head-bar { display: flex; align-items: center; justify-content: space-between; }
.title { font-size: 16px; font-weight: 700; display: flex; align-items: center; gap: 8px; }
.kpis { display: grid; grid-template-columns: repeat(5, 1fr); gap: 10px; }
.kpi { background: var(--gd-card, var(--el-bg-color)); border: 1px solid var(--el-border-color-lighter); border-radius: 10px; padding: 10px 14px; display: flex; flex-direction: column; gap: 2px; }
.kpi span { font-size: 12px; color: var(--gd-text-2, #8e8e93); }
.kpi b { font-size: 22px; font-variant-numeric: tabular-nums; }
.kpi small { font-size: 11px; color: var(--gd-text-2, #8e8e93); }
.b { color: #007aff; } .g { color: #34c759; } .o { color: #ff9500; } .r { color: #e8453c; }
.grid2 { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; flex: 1; min-height: 0; }
.panel { background: var(--gd-card, var(--el-bg-color)); border: 1px solid var(--el-border-color-lighter); border-radius: 10px; padding: 12px 14px; display: flex; flex-direction: column; overflow: hidden; }
.pt { font-size: 13px; font-weight: 700; margin-bottom: 8px; }
.funnel { display: flex; flex-direction: column; gap: 8px; }
.frow { display: flex; align-items: center; gap: 8px; font-size: 12px; }
.fl { width: 82px; text-align: right; color: var(--gd-text-2, #666); }
.ftrack { flex: 1; background: var(--el-fill-color-light); border-radius: 6px; height: 22px; overflow: hidden; }
.fbar { height: 100%; color: #fff; font-weight: 700; font-size: 11px; display: flex; align-items: center; padding-left: 8px; border-radius: 6px; transition: width .3s; }
.fp { width: 46px; font-variant-numeric: tabular-nums; color: var(--gd-text-2, #666); }
.roles { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; }
.rcell { background: var(--el-fill-color-light); border-radius: 8px; padding: 8px 10px; text-align: center; }
.rcell span { display: block; font-size: 11px; color: var(--gd-text-2, #8e8e93); }
.rcell b { font-size: 17px; color: #e8453c; }
</style>
