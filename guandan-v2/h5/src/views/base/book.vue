<template>
  <div class="page no-tab">
    <NavBar />
    <template v-if="d">
      <div class="head"><h2>{{ d.baseName }}</h2><div class="caption">营业时间 {{ d.businessHours }} · 可预约 {{ d.maxDays }} 天内</div></div>
      <div class="days">
        <div v-for="x in days" :key="x.v" class="day" :class="{ on: date === x.v }" @click="date = x.v; load()"><span>{{ x.w }}</span><b>{{ x.d }}</b></div>
      </div>
      <div class="segment">
        <div v-for="s in d.slots" :key="s.slot" :class="{ on: slot === s.slot, off: s.past }" @click="!s.past && (slot = s.slot, tableId = null)">{{ s.slot }}<i>{{ s.past ? '已过' : '空 ' + s.free }}</i></div>
      </div>
      <div class="tables">
        <div v-for="t in d.tables" :key="t.id" class="tb" :class="cls(t)" @click="pick(t)">
          <div class="tn">{{ t.tableName }}</div>
          <div class="footnote">{{ t.tableType === 2 ? '包间' : '大厅' }} · {{ t.capacity }} 人</div>
          <div class="st">{{ label(t) }}</div>
        </div>
      </div>
      <van-empty v-if="!d.tables.length" description="该基地暂未开放线上订桌" />
      <p class="footnote tip">到店后在“我的 → 核销码”出示给店员即可签到，可使用会员卡次数或免费券抵扣；时段开始前可免费取消。</p>
      <div class="bottom-bar">
        <van-button round plain icon="orders-o" @click="$router.push('/mine/bookings')">我的预约</van-button>
        <van-button round block type="primary" :disabled="!tableId" :loading="saving" @click="book">{{ tableId ? `预约 ${tableName} · ${slot}` : '请选择空闲牌桌' }}</van-button>
      </div>
    </template>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { showConfirmDialog, showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import NavBar from '@/components/NavBar.vue'
const W = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
const route = useRoute(), router = useRouter()
const d = ref(null), date = ref(dayjs().format('YYYY-MM-DD')), slot = ref(''), tableId = ref(null), saving = ref(false)
const days = computed(() => Array.from({ length: (d.value?.maxDays || 7) + 1 }, (_, i) => {
  const x = dayjs().add(i, 'day')
  return { v: x.format('YYYY-MM-DD'), d: x.format('M/D'), w: i === 0 ? '今天' : i === 1 ? '明天' : W[x.day()] }
}))
const idx = computed(() => d.value.slots.findIndex(s => s.slot === slot.value))
const cell = t => t.cells[idx.value] || {}
const tableName = computed(() => d.value.tables.find(t => t.id === tableId.value)?.tableName)
const cls = t => ({ busy: !cell(t).free, mine: cell(t).mine, on: tableId.value === t.id })
const label = t => (cell(t).mine ? '我的预约' : !cell(t).free ? '已约满' : tableId.value === t.id ? '已选择' : t.price ? `参考价 ¥${t.price}` : '可预约')
function pick(t) { if (cell(t).free) tableId.value = tableId.value === t.id ? null : t.id }
async function load() {
  d.value = (await get('/app/booking/availability', { baseId: route.params.id, date: date.value })).data
  const s = d.value.slots.find(x => x.slot === slot.value && !x.past) || d.value.slots.find(x => !x.past)
  slot.value = s?.slot || ''; tableId.value = null
}
async function book() {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  await showConfirmDialog({ title: '确认预约', message: `${d.value.baseName}\n${tableName.value} · ${dayjs(date.value).format('M月D日')} ${slot.value}` })
  saving.value = true
  try {
    const r = await post('/app/booking', { baseId: Number(route.params.id), tableId: tableId.value, bookDate: date.value, slot: slot.value })
    showSuccessToast(r.msg); load()
  } finally { saving.value = false }
}
onMounted(load)
</script>
<style scoped>
.bottom-bar .van-button:not(.van-button--block) { flex-shrink: 0; white-space: nowrap; }
.head { padding: 12px 20px 6px; } .head h2 { margin: 0 0 4px; font-size: 22px; }
.days { display: flex; gap: 8px; overflow-x: auto; padding: 8px 16px 12px; scrollbar-width: none; }
.day { flex-shrink: 0; width: 56px; padding: 8px 0; border-radius: 12px; background: var(--ios-card); display: flex; flex-direction: column; align-items: center; gap: 2px; font-size: 12px; color: var(--ios-text-2); }
.day b { font-size: 15px; color: var(--ios-text); } .day.on { background: var(--ios-red); color: #fff; } .day.on b { color: #fff; }
.segment > div { display: flex; flex-direction: column; align-items: center; line-height: 1.3; }
.segment i { font-style: normal; font-size: 11px; opacity: .7; } .segment .off { opacity: .4; }
.tables { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; padding: 12px 16px; }
.tb { background: var(--ios-card); border-radius: 14px; padding: 14px; border: 1.5px solid transparent; display: flex; flex-direction: column; gap: 4px; }
.tn { font-size: 16px; font-weight: 600; } .st { font-size: 13px; color: var(--ios-green); margin-top: 4px; }
.tb.busy { opacity: .5; } .tb.busy .st { color: var(--ios-text-3); }
.tb.mine { opacity: 1; } .tb.mine .st { color: var(--ios-blue); }
.tb.on { border-color: var(--ios-red); } .tb.on .st { color: var(--ios-red); font-weight: 600; }
.tip { margin: 0 24px; }
</style>
