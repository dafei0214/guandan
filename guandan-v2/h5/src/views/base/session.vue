<template>
  <div class="page no-tab">
    <NavBar title="到店选桌开台与点茶" />
    <!-- 进行中的开台单 -->
    <template v-if="activeSess.length">
      <div class="section-title">我当前进行中的开台</div>
      <div v-for="s in activeSess" :key="s.id" class="card card-pad act-card">
        <div class="ac-hd"><b>{{ s.tableName }}</b><van-tag type="warning">开台中 · {{ s.bookedMinutes }}分</van-tag></div>
        <div class="footnote">{{ s.sessionNo }} · 台费 ¥{{ fmt(s.tableAmount) }} + 茶水 ¥{{ fmt(s.teaAmount) }}<template v-if="s.discountAmount > 0"> − 最优折 ¥{{ fmt(s.discountAmount) }}</template></div>
        <div v-if="s.discountSource" class="footnote" style="color:#16a34a">折扣：{{ s.discountSource }}</div>
        <div v-if="parseTea(s).length" class="tea-tags">
          <span v-for="(ti, idx) in parseTea(s)" :key="idx">{{ ti.name }} ×{{ ti.qty }}</span>
        </div>
        <div class="ac-pay">
          <span>应收 <b>¥{{ fmt(s.payAmount) }}</b></span>
          <div style="display:flex;gap:5px;flex-wrap:wrap;justify-content:flex-end">
            <van-button v-if="Number(s.teaAmount || 0) === 0" size="mini" round plain type="danger" :disabled="busy" @click="cancelSess(s)">取消</van-button>
            <van-button size="mini" round plain :disabled="busy" @click="extend(s)">+1h续时</van-button>
            <van-button size="mini" round plain type="warning" :disabled="busy" @click="openTea(s)">点茶</van-button>
            <van-button size="mini" round type="primary" :disabled="busy" @click="openSettle(s)">结账</van-button>
          </div>
        </div>
      </div>
    </template>

    <div class="section-title">实时桌台大盘（空闲 {{ freeCount }} / 共 {{ tables.length }} 桌）</div>
    <div class="flt-bar">
      <span v-for="o in FILTERS" :key="o.k" :class="{ on: flt === o.k }" @click="flt = o.k">{{ o.label }}</span>
    </div>
    <div class="t-grid">
      <div v-for="t in shownTables" :key="t.id" class="t-box" :class="{ busy: t.busy, room: t.tableType === 2 }" @click="!t.busy && pickTable(t)">
        <div class="tb-top">
          <b>{{ t.tableName }}</b>
          <span class="st">{{ t.busy ? '使用中' : '空闲' }}</span>
        </div>
        <div class="footnote">{{ t.tableType === 2 ? '独立包间' : '标准赛台' }} · {{ t.capacity }}人 · ¥{{ Number(t.price || 0) }}/3h</div>
      </div>
    </div>
    <div style="height:28px" />

    <!-- 点茶加单弹窗 -->
    <van-popup v-model:show="teaShow" round position="bottom" closeable :style="{ padding: '16px 16px 24px' }">
      <div style="font-size:16px;font-weight:800;margin-bottom:10px">扫码加点茶水 / 茶点</div>
      <div v-for="it in TEA_MENU" :key="it.name" class="tea-row">
        <div><b>{{ it.name }}</b><div class="footnote">¥{{ it.price }}</div></div>
        <van-button size="mini" round type="primary" plain @click="addTea(it)">+ 加单</van-button>
      </div>
    </van-popup>

    <!-- 结账方式弹窗 -->
    <van-popup v-model:show="settleShow" round position="bottom" closeable :style="{ padding: '16px 16px 24px' }">
      <div style="font-size:16px;font-weight:800;text-align:center">选择结账方式</div>
      <div style="font-size:28px;font-weight:800;color:#c81e1e;text-align:center;margin:6px 0 12px">¥{{ fmt(curSess?.payAmount) }}</div>
      <div style="display:flex;flex-direction:column;gap:8px">
        <van-button round block type="warning" :loading="busy" @click="doSettle('SILVER')">银票预付结账（余 ¥{{ fmt(wallet.silver) }}）</van-button>
        <van-button round block type="primary" plain :loading="busy" @click="doSettle('BALANCE')">储值余额结账（余 ¥{{ fmt(wallet.balance) }}）</van-button>
        <van-button round block type="success" :loading="busy" @click="doSettle('MOCK_WX')">模拟微信支付结账</van-button>
      </div>
    </van-popup>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import NavBar from '@/components/NavBar.vue'

const TEA_MENU = [
  { name: '永川秀芽功夫茶（壶）', price: 48 },
  { name: '重庆老鹰茶（壶）', price: 32 },
  { name: '山城瓜子花生茶点拼盘', price: 28 },
  { name: '时令水果双人拼盘', price: 58 },
  { name: '商务简餐套餐（份）', price: 38 }
]
const FILTERS = [
  { k: 'ALL', label: '全部桌台' },
  { k: 'FREE', label: '仅看空闲' },
  { k: 'HALL', label: '标准赛台' },
  { k: 'ROOM', label: '独立包间' }
]
const route = useRoute(), router = useRouter()
const baseId = Number(route.params.id || 7)
const tables = ref([]), myList = ref([]), teaShow = ref(false), settleShow = ref(false), curSess = ref(null)
const flt = ref('ALL'), busy = ref(false), wallet = ref({ silver: 0, balance: 0 })
const activeSess = computed(() => myList.value.filter(s => s.status === 0))
const freeCount = computed(() => tables.value.filter(t => !t.busy).length)
const shownTables = computed(() => tables.value.filter(t => {
  if (flt.value === 'FREE') return !t.busy
  if (flt.value === 'HALL') return t.tableType !== 2
  if (flt.value === 'ROOM') return t.tableType === 2
  return true
}))
const fmt = v => Number(v || 0).toFixed(2)
function parseTea(s) {
  try { return JSON.parse(s.teaItemsJson || '[]') } catch { return [] }
}

async function load() {
  tables.value = (await get(`/app/ops/base/${baseId}/tables`)).data || []
  if (getToken()) {
    const [ms, vp] = await Promise.all([get('/app/ops/sessions/my'), get('/app/ops/vip/my')])
    myList.value = ms.data || []
    wallet.value = { silver: vp.data?.silverBalance || 0, balance: vp.data?.balance || 0 }
  }
}
async function pickTable(t) {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  try {
    await showConfirmDialog({ title: '确认开台', message: `立即开启【${t.tableName}】3小时（基准 ¥${t.price}，系统将自动套用不限次场馆卡或平台VIP最优折）？` })
  } catch { return }
  busy.value = true
  try {
    await post('/app/ops/sessions/open', { baseId, tableId: t.id, minutes: 180, players: 4 })
    showSuccessToast('开台成功'); await load()
  } finally { busy.value = false }
}
async function cancelSess(s) {
  try {
    await showConfirmDialog({ title: '取消空台', message: `确定取消【${s.tableName}】开台单并释放桌台吗？（仅未点茶可自助取消）` })
  } catch { return }
  busy.value = true
  try {
    await post(`/app/ops/sessions/${s.id}/cancel`)
    showSuccessToast('已取消开台'); await load()
  } finally { busy.value = false }
}
async function extend(s) {
  busy.value = true
  try {
    await post(`/app/ops/sessions/${s.id}/extend`, { addMinutes: 60 })
    showSuccessToast('已续时 1 小时'); await load()
  } finally { busy.value = false }
}
function openTea(s) { curSess.value = s; teaShow.value = true }
async function addTea(it) {
  busy.value = true
  try {
    await post(`/app/ops/sessions/${curSess.value.id}/tea`, { items: [{ name: it.name, price: it.price, qty: 1 }] })
    showSuccessToast(`已加单 ${it.name}`); teaShow.value = false; await load()
  } finally { busy.value = false }
}
function openSettle(s) { curSess.value = s; settleShow.value = true }
async function doSettle(pm) {
  busy.value = true
  try {
    await post(`/app/ops/sessions/${curSess.value.id}/settle`, { payMethod: pm })
    showSuccessToast('结账成功'); settleShow.value = false; await load()
  } finally { busy.value = false }
}
onMounted(load)
</script>
<style scoped>
.act-card { margin-bottom: 8px; }
.ac-hd { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
.ac-pay { display: flex; justify-content: space-between; align-items: center; margin-top: 8px; padding-top: 8px; border-top: .5px solid var(--ios-sep); }
.ac-pay b { color: #c81e1e; font-size: 17px; }
.t-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; padding: 0 16px; }
.t-box { background: var(--ios-card); border-radius: 12px; padding: 11px 12px; border: 1px solid #e2e8f0; cursor: pointer; }
.t-box.room { border-color: #f59e0b; background: #fffdf5; }
.t-box.busy { opacity: .55; background: #f1f5f9; cursor: not-allowed; }
.tb-top { display: flex; justify-content: space-between; align-items: center; gap: 4px; margin-bottom: 4px; font-size: 13px; }
.st { font-size: 10px; padding: 1px 6px; border-radius: 99px; background: #dcfce7; color: #166534; flex-shrink: 0; }
.t-box.busy .st { background: #fee2e2; color: #991b1b; }
.tea-row { display: flex; justify-content: space-between; align-items: center; padding: 10px 0; border-bottom: .5px solid var(--ios-sep); }
.tea-tags { display: flex; flex-wrap: wrap; gap: 4px; margin-top: 5px; }
.tea-tags span { font-size: 10.5px; background: #fffbeb; color: #92400e; padding: 1px 7px; border-radius: 99px; border: .5px solid #fde68a; }
.flt-bar { display: flex; gap: 6px; padding: 0 16px 10px; overflow-x: auto; }
.flt-bar span { font-size: 12px; padding: 4px 12px; border-radius: 99px; background: var(--ios-card); color: var(--ios-text-2); border: .5px solid var(--ios-sep); white-space: nowrap; cursor: pointer; }
.flt-bar span.on { background: #c81e1e; color: #fff; border-color: #c81e1e; font-weight: 700; }
</style>
