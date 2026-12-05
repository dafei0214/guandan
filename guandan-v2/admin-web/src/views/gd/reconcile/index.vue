<template>
  <div style="display:flex;flex-direction:column;gap:12px">
    <!-- BP §15.7 首屏固定 8 数 KPI -->
    <el-card shadow="never">
      <template #header>
        <div class="hd">
          <b>BP §15.7 经营首屏固定 8 数 KPI</b>
          <div style="display:flex;gap:8px;flex-wrap:wrap">
            <el-button size="small" type="primary" :loading="busy" @click="runToday">执行今日三套账对账</el-button>
            <el-button size="small" type="warning" plain @click="runAssess">刷新本月门店考核</el-button>
            <el-button size="small" plain @click="runMatchJob">触发约局自动取消/24h复盘</el-button>
          </div>
        </div>
      </template>
      <div class="kpi8">
        <div class="k"><b>{{ kpi.dau ?? '-' }}</b><span>今日日活</span></div>
        <div class="k"><b>{{ kpi.newRealAuth ?? '-' }}</b><span>今日新增实名</span></div>
        <div class="k"><b>{{ kpi.matchFillRate ?? '-' }}%</b><span>约局成局率</span></div>
        <div class="k"><b>{{ kpi.avgEventPlayers ?? '-' }}</b><span>场均参赛人数</span></div>
        <div class="k"><b>{{ kpi.vipConvRate ?? '-' }}%</b><span>会员转化率</span></div>
        <div class="k"><b>{{ kpi.eventCount ?? '-' }}</b><span>累计赛事场次</span></div>
        <div class="k"><b>{{ kpi.authApplyCount ?? '-' }}</b><span>认证申报数</span></div>
        <div class="k red"><b>¥{{ fmt(kpi.splitTotal) }}</b><span>四向分账总额</span></div>
      </div>
    </el-card>

    <el-tabs v-model="tab" type="border-card">
      <el-tab-pane label="三套账日结对账（>0.1%告警）" name="daily">
        <CrudPage ref="crud" :config="config" />
      </el-tab-pane>

      <el-tab-pane label="月结三表（收入 / 分账 / 预收备付）" name="monthly">
        <div style="display:flex;gap:8px;align-items:center;margin-bottom:10px">
          <el-date-picker v-model="period" type="month" value-format="YYYY-MM" size="small" style="width:140px" :clearable="false" @change="loadPeriodData" />
          <el-button size="small" type="primary" @click="loadPeriodData">查询月结三表</el-button>
        </div>
        <div v-if="mon" style="display:grid;grid-template-columns:repeat(3,1fr);gap:10px;margin-bottom:12px">
          <el-card shadow="never"><div>确认业务收入（不含储值预收）</div><b style="font-size:20px;color:#16a34a">¥{{ fmt(mon.recognizedRevenue) }}</b></el-card>
          <el-card shadow="never"><div>对外四向分账（奖池+渠道+运营）</div><b style="font-size:20px;color:#d97706">¥{{ fmt(mon.outSplitAmount) }}</b></el-card>
          <el-card shadow="never"><div>平台留存校验（收入 − 分账）</div><b style="font-size:20px;color:#1d4ed8">¥{{ fmt(mon.platformRetained) }}</b></el-card>
        </div>
        <el-table v-if="mon" :data="mon.incomeTable || []" size="small" border style="margin-bottom:12px">
          <el-table-column prop="bizName" label="业务线" />
          <el-table-column prop="orders" label="订单笔数" width="100" />
          <el-table-column prop="net_income" label="净收金额(元)" width="130" />
          <el-table-column prop="refunded" label="退款金额(元)" width="130" />
        </el-table>
        <el-alert v-if="mon?.prepaidTable" type="info" show-icon :closable="false"
          :title="`预收款专户备付总额：¥${fmt(mon.prepaidTable.totalPrepaidCoverage)}（储值余额 ¥${fmt(mon.prepaidTable.memberBalance)} + 银票 ¥${fmt(mon.prepaidTable.silverTicket)} + 掼豆 ${mon.prepaidTable.beansCount} 豆折 ¥${fmt(mon.prepaidTable.beansYuan)}）`"
          :description="mon.prepaidTable.note" />
      </el-tab-pane>

      <el-tab-pane label="门店 4 项月度考核与红黄牌" name="store">
        <el-table :data="stores" size="small" border>
          <el-table-column prop="period" label="月份" width="88" />
          <el-table-column prop="baseName" label="门店 / 基地" min-width="180" />
          <el-table-column prop="matchFillRate" label="成局率(≥70%)" width="112" />
          <el-table-column prop="repurchaseRate" label="复购率(≥40%)" width="112" />
          <el-table-column prop="complaintRate" label="投诉率(≤3%)" width="108" />
          <el-table-column prop="onlineSettleRate" label="线上占比(≥80%)" width="120" />
          <el-table-column prop="consecFailMonths" label="连未达标月" width="96" />
          <el-table-column label="处置等级" width="110">
            <template #default="{ row }">
              <el-tag :type="row.actionLevel === 2 ? 'danger' : row.actionLevel === 1 ? 'warning' : 'success'" size="small">
                {{ row.actionLevel === 2 ? '暂停导流' : row.actionLevel === 1 ? '督导名单' : '正常' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="failReasons" label="考核结论" min-width="160" />
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { get, post } from '@/api/request'

const crud = ref(), tab = ref('daily'), busy = ref(false)
const kpi = ref({}), mon = ref(null), stores = ref([])
const period = ref(new Date().toISOString().slice(0, 7))
const fmt = v => Number(v || 0).toFixed(2)

async function loadAll() {
  const [k, m, s] = await Promise.all([
    get('/admin/gd/reconcile/kpi8'),
    get('/admin/gd/reconcile/monthly', { period: period.value }),
    get('/admin/gd/reconcile/assessments', { period: period.value })
  ])
  kpi.value = k.data || {}; mon.value = m.data; stores.value = s.data || []
}
async function loadPeriodData() {
  const [m, s] = await Promise.all([
    get('/admin/gd/reconcile/monthly', { period: period.value }),
    get('/admin/gd/reconcile/assessments', { period: period.value })
  ])
  mon.value = m.data; stores.value = s.data || []
}
async function runToday() {
  busy.value = true
  try {
    const r = await post('/admin/gd/reconcile/run')
    ElMessage.success(`对账完成：差异率 ${r.data?.diffRatePct ?? 0}%`)
    crud.value?.load?.(); loadAll()
  } finally { busy.value = false }
}
async function runAssess() {
  const r = await post(`/admin/gd/reconcile/assessments/run?period=${period.value}`)
  stores.value = r.data || []; tab.value = 'store'; ElMessage.success('门店考核已刷新')
}
async function runMatchJob() {
  const r = await post('/admin/gd/reconcile/match-lifecycle/run')
  ElMessage.success(`自动取消未成局 ${r.data?.autoCanceled || 0} 场，发送24h复盘 ${r.data?.recapSent || 0} 场`)
}
async function markChecked(r) {
  try {
    const { value } = await ElMessageBox.prompt(`核销 ${r.bizDate} 对账差异（原始差异留痕将被保留，遵循审资分离）：`, '人工核销差异', {
      inputValue: '财务人工核对渠道回单一致'
    })
    await post(`/admin/gd/reconcile/${r.id}/check`, { note: value })
    ElMessage.success('已人工核销'); crud.value?.load?.()
  } catch {}
}

const config = {
  title: '日结对账台账', api: '/admin/gd/reconcile', perm: 'gd:reconcile', noAdd: true, noEdit: true, noDelete: true,
  search: [{ prop: 'bizDate', label: '日期' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_reconcile_status' }],
  columns: [
    { prop: 'bizDate', label: '日期', minWidth: 102 },
    { prop: 'orderCount', label: '订单数', minWidth: 70 },
    { prop: 'orderGrossAmount', label: '业务应收', type: 'money', minWidth: 88 },
    { prop: 'payNetAmount', label: '支付实收', type: 'money', minWidth: 88 },
    { prop: 'walletPayAmount', label: '钱包/银票扣', type: 'money', minWidth: 96 },
    { prop: 'refundAmount', label: '退款', type: 'money', minWidth: 78 },
    { prop: 'prepaidBalance', label: '期末预收款', type: 'money', minWidth: 98 },
    { prop: 'diffAmount', label: '差异额', type: 'money', minWidth: 78 },
    { prop: 'diffRatePct', label: '差异率(%)', minWidth: 86 },
    { prop: 'status', label: '状态', dict: 'gd_reconcile_status', minWidth: 112 },
    { prop: 'alertMsg', label: '说明', minWidth: 200, showOverflowTooltip: true }
  ],
  actions: [{ label: '人工核销', type: 'warning', perm: 'gd:reconcile:edit', show: r => r.status === 1, click: markChecked }]
}
onMounted(loadAll)
</script>
<style scoped>
.hd { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 8px; }
.kpi8 { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; }
.k { background: #f8fafc; border-radius: 10px; padding: 12px; text-align: center; }
.k.red { background: #fef2f2; color: #b91c1c; }
.k b { display: block; font-size: 22px; font-weight: 800; }
.k span { font-size: 12px; color: #64748b; }
</style>
