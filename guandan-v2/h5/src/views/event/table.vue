<template>
  <div class="page no-tab">
    <NavBar />
    <template v-if="t">
      <div class="head">
        <div class="caption">{{ ev.name }}</div>
        <h2>第 {{ t.roundNo }} 轮 · {{ t.tableNo }} 号桌 <span class="chip" :class="TS[t.status][1]">{{ TS[t.status][0] }}</span></h2>
      </div>
      <div class="card card-pad score">
        <div class="sd" :class="{ me: t.mySide === 'A' }"><span class="tag">A 方{{ t.mySide === 'A' ? '（我方）' : '' }}</span><div class="nm">{{ t.namesA }}</div></div>
        <div class="big">{{ total[0] }}<i>:</i>{{ total[1] }}</div>
        <div class="sd" :class="{ me: t.mySide === 'B' }"><span class="tag">B 方{{ t.mySide === 'B' ? '（我方）' : '' }}</span><div class="nm">{{ t.namesB }}</div></div>
      </div>
      <div v-if="t.remark && t.status === 3" class="card card-pad warn"><van-icon name="warning-o" /> {{ t.remark }}</div>

      <template v-if="mode === 'edit'">
        <div class="section-title">逐副录入 <span class="caption">共 {{ deals.length }} 副</span></div>
        <div v-for="s in ['A', 'B']" :key="s" class="card card-pad quick">
          <div class="qt">{{ s }} 方胜{{ t.mySide === s ? '（我方）' : '' }}</div>
          <div class="qb">
            <span v-for="o in TYPES" :key="o.t" class="qbtn" :class="{ mine: t.mySide === s }" @click="deals.push({ w: s, t: o.t })">{{ o.l }}<i>{{ o.s }}</i></span>
          </div>
        </div>
      </template>
      <div v-if="deals.length" class="card">
        <div v-for="(d, i) in deals" :key="i" class="deal">
          <span class="di">第 {{ i + 1 }} 副</span>
          <span class="dw" :class="d.w === t.mySide ? 'g' : ''">{{ d.w }} 方 {{ TYPES[d.t - 1].l }}</span>
          <span class="ds">{{ d.w === 'A' ? TYPES[d.t - 1].s : TYPES[d.t - 1].r }}</span>
          <van-icon v-if="mode === 'edit'" name="cross" class="dx" @click="deals.splice(i, 1)" />
        </div>
      </div>
      <van-empty v-else-if="mode !== 'edit'" description="本桌还未录入成绩" />
      <p class="footnote tip">{{ tip }}</p>

      <div class="bottom-bar">
        <template v-if="mode === 'edit'">
          <van-button round plain icon="replay" :disabled="!deals.length" @click="deals.pop()">撤销一副</van-button>
          <van-button round block type="primary" :disabled="!deals.length" :loading="saving" @click="submit">提交成绩 {{ total[0] }}:{{ total[1] }}</van-button>
        </template>
        <template v-else-if="mode === 'confirm'">
          <van-button round plain type="danger" @click="dispute">有异议</van-button>
          <van-button round block type="primary" :loading="saving" @click="confirm">确认成绩无误</van-button>
        </template>
        <van-button v-else-if="mode === 'login'" round block type="primary" @click="$router.push({ path: '/login', query: { redirect: $route.fullPath } })">登录后录分</van-button>
        <van-button v-else round block plain icon="bar-chart-o" @click="$router.push(`/event/${ev.id}/live`)">查看实时榜单</van-button>
      </div>
    </template>
    <van-dialog v-model:show="showDispute" title="提出异议" show-cancel-button confirm-button-text="提交异议" :before-close="onDispute">
      <van-field v-model="reason" type="textarea" rows="3" maxlength="100" placeholder="请说明异议，如：第 3 副应为我方双上" />
    </van-dialog>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showDialog, showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import NavBar from '@/components/NavBar.vue'
const TS = { 0: ['待录分', 'gray'], 1: ['待确认', 'orange'], 2: ['已确认', 'green'], 3: ['有异议', 'red'], 4: ['轮空', 'gray'] }
const TYPES = [{ t: 1, l: '双上', s: '6:0', r: '0:6' }, { t: 2, l: '头游+三游', s: '5:1', r: '1:5' }, { t: 3, l: '头游+末游', s: '4:2', r: '2:4' }]
const route = useRoute(), router = useRouter()
const t = ref(null), ev = ref(null), deals = ref([]), saving = ref(false)
const total = computed(() => {
  let a = 0, b = 0
  for (const d of deals.value) { const w = 7 - d.t, l = d.t - 1; if (d.w === 'A') { a += w; b += l } else { b += w; a += l } }
  return deals.value.length ? [a, b] : [t.value?.scoreA ?? 0, t.value?.scoreB ?? 0]
})
const live = computed(() => ev.value && ev.value.status === 1 && t.value.roundNo === ev.value.currentRound)
const mode = computed(() => {
  if (!t.value) return ''
  if (!live.value || t.value.status === 2 || t.value.status === 4) return 'view'
  if (!getToken()) return 'login'
  if (!t.value.mySide) return 'view'
  if (t.value.status === 1) return t.value.submitSide === t.value.mySide ? 'edit' : 'confirm'
  return 'edit'
})
const tip = computed(() => ({
  edit: t.value?.status === 1 ? '已提交，等待对方确认；确认前可修改后重新提交。' : '每打完一副点一次结果，全部打完后提交，由对方选手确认后计入榜单。',
  confirm: `${t.value?.submitName || '对方'} 已提交成绩，请逐副核对；确认后计入榜单，有误请点“有异议”。`,
  login: '本桌选手登录后即可录分或确认成绩。',
  view: t.value?.status === 2 ? `成绩已确认${t.value.confirmName ? '（' + t.value.confirmName + ' 确认）' : ''}。` : t.value?.status === 4 ? '本轮轮空，记场分 1。' : '仅本桌选手可以录分。'
}[mode.value] || ''))
async function load() {
  const r = await get('/app/event-table/' + route.params.id, { sig: route.query.sig || undefined })
  t.value = r.data.table; ev.value = r.data.event
  deals.value = (r.data.deals || []).map(d => ({ w: d.w, t: Number(d.t) }))
}
async function submit() {
  await showConfirmDialog({ title: '提交成绩', message: `共 ${deals.value.length} 副，A ${total.value[0]} : ${total.value[1]} B，提交后由对方确认。` })
  saving.value = true
  try { const r = await post(`/app/event-table/${t.value.id}/submit`, { deals: deals.value }); showSuccessToast(r.msg); load() } finally { saving.value = false }
}
async function confirm() {
  saving.value = true
  try { const r = await post(`/app/event-table/${t.value.id}/confirm`, { agree: true }); showSuccessToast(r.msg); router.replace(`/event/${ev.value.id}/live`) } finally { saving.value = false }
}
const showDispute = ref(false), reason = ref('')
function dispute() { reason.value = ''; showDispute.value = true }
async function onDispute(action) {
  if (action !== 'confirm') return true
  try {
    const r = await post(`/app/event-table/${t.value.id}/confirm`, { agree: false, reason: reason.value })
    showDialog({ title: '已提出异议', message: r.msg }); load(); return true
  } catch { return false }
}
onMounted(load)
</script>
<style scoped>
.bottom-bar .van-button:not(.van-button--block) { flex-shrink: 0; white-space: nowrap; }
.head { padding: 12px 20px 8px; } .head h2 { margin: 4px 0; font-size: 22px; display: flex; align-items: center; gap: 8px; }
.score { display: flex; align-items: center; gap: 8px; text-align: center; }
.sd { flex: 1; min-width: 0; } .sd .tag { font-size: 12px; color: var(--ios-text-3); } .sd .nm { font-size: 15px; font-weight: 600; margin-top: 4px; word-break: break-all; }
.sd.me .nm, .sd.me .tag { color: var(--ios-red); }
.big { font-size: 40px; font-weight: 700; font-variant-numeric: tabular-nums; display: flex; gap: 4px; } .big i { font-style: normal; color: var(--ios-text-3); }
.warn { color: var(--ios-red); font-size: 14px; }
.quick .qt { font-size: 13px; color: var(--ios-text-2); margin-bottom: 8px; }
.qb { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; }
.qbtn { background: var(--ios-fill); border-radius: 10px; padding: 10px 4px; text-align: center; font-size: 14px; font-weight: 500; display: flex; flex-direction: column; gap: 2px; user-select: none; }
.qbtn:active { opacity: .6; } .qbtn i { font-style: normal; font-size: 12px; color: var(--ios-text-3); }
.qbtn.mine { background: rgba(255, 59, 48, .1); color: var(--ios-red); }
.deal { display: flex; align-items: center; gap: 10px; padding: 11px 16px; position: relative; }
.deal + .deal::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.di { width: 52px; font-size: 13px; color: var(--ios-text-3); } .dw { flex: 1; } .dw.g { color: var(--ios-red); font-weight: 500; }
.ds { font-variant-numeric: tabular-nums; font-weight: 600; } .dx { color: var(--ios-text-3); padding: 4px; }
.tip { margin: 4px 24px 0; }
</style>
