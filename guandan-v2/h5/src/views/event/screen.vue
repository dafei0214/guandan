<template>
  <div class="screen-root">
    <header class="scr-head">
      <div class="scr-left">
        <span class="badge-live" :class="{ done: ev?.status === 2 }">
          <i class="dot" />{{ ev?.status === 1 ? 'LIVE 实时投屏' : ev?.status === 2 ? '已完赛 · 终榜' : '赛前准备中' }}
        </span>
        <img src="/logo.png" alt="山城约掼" style="width:32px;height:32px;border-radius:8px;object-fit:cover;flex-shrink:0" />
        <h1 class="scr-title">{{ ev?.name || '山城约掼竞技大屏' }}</h1>
      </div>
      <div class="scr-meta">
        <span class="pill">{{ FORMAT_MAP[ev?.format] || '积分编排赛' }}</span>
        <span class="pill gold">规则 {{ ev?.scoringRuleVersion || 'V2026.1' }}</span>
        <span class="pill">第 <b>{{ d?.round || 0 }}</b> / {{ ev?.totalRounds || '-' }} 轮</span>
        <span class="clock">{{ nowText }}</span>
        <button class="act-btn" @click="toggleFull">{{ isFull ? '退出全屏' : '全屏' }}</button>
        <button class="act-btn ghost" @click="exit">返回</button>
      </div>
    </header>

    <main class="scr-body">
      <section class="panel tables-panel">
        <div class="panel-head">
          <div class="ph-title">
            <span>本轮对阵桌牌</span>
            <small>{{ ev?.baseName || '' }} · 共 {{ tables.length }} 桌</small>
          </div>
          <div class="ph-ctrl">
            <label class="auto-chk"><input v-model="autoPage" type="checkbox" /> 自动翻页</label>
            <button class="pg-btn" :disabled="totalPages <= 1" @click="prevPage">‹</button>
            <span class="pg-ind">{{ page + 1 }} / {{ totalPages }}</span>
            <button class="pg-btn" :disabled="totalPages <= 1" @click="nextPage">›</button>
          </div>
        </div>
        <div v-if="pageTables.length" class="table-grid">
          <div v-for="t in pageTables" :key="t.id" class="t-card" :class="'st-' + t.status">
            <div class="t-top">
              <span class="t-no">{{ t.tableNo }} 号桌</span>
              <span class="t-st">{{ TS[t.status] || '待录分' }}</span>
            </div>
            <div class="t-row" :class="{ win: t.status === 2 && t.scoreA > t.scoreB }">
              <span class="side-tag">A</span>
              <span class="side-name">{{ t.namesA || '待定' }}</span>
              <b class="side-score">{{ t.scoreA ?? '-' }}</b>
            </div>
            <div class="t-row" :class="{ win: t.status === 2 && t.scoreB > t.scoreA }">
              <span class="side-tag b">B</span>
              <span class="side-name">{{ t.status === 4 ? '本轮轮空（记场分1）' : (t.namesB || '待定') }}</span>
              <b class="side-score">{{ t.status === 4 ? '—' : (t.scoreB ?? '-') }}</b>
            </div>
          </div>
        </div>
        <div v-else class="scr-empty">尚未编排本轮对阵，请等待裁判员发布桌位</div>
      </section>

      <section class="panel rank-panel">
        <div class="panel-head">
          <div class="ph-title">
            <span>实时积分榜 TOP 10</span>
            <small>{{ d?.individual ? '个人赛' : '双人/团体赛' }} · 5 秒自动同步</small>
          </div>
        </div>
        <div class="rk-table">
          <div class="rk-row rk-th">
            <span class="c-rk">名次</span>
            <span class="c-nm">选手 / 队伍</span>
            <span class="c-num">场分</span>
            <span class="c-num">小分</span>
            <span class="c-num">净胜</span>
          </div>
          <div v-for="s in topStandings" :key="s.signupId" class="rk-row" :class="{ top3: s.rank <= 3 }">
            <span class="c-rk"><i :class="'medal m' + s.rank">{{ s.rank }}</i></span>
            <span class="c-nm">{{ s.name }}</span>
            <b class="c-num gold">{{ s.point }}</b>
            <span class="c-num">{{ s.score }}</span>
            <span class="c-num" :class="s.net > 0 ? 'up' : s.net < 0 ? 'dn' : ''">{{ s.net > 0 ? '+' : '' }}{{ s.net }}</span>
          </div>
          <div v-if="!topStandings.length" class="scr-empty">暂无榜单数据</div>
        </div>
      </section>
    </main>

    <footer class="scr-foot">
      <span class="foot-tag">成绩播报</span>
      <div class="ticker-wrap">
        <div class="ticker-text">
          <span v-for="(msg, i) in tickerList" :key="i" class="tick-item">{{ msg }}</span>
        </div>
      </div>
      <span class="foot-sync">同步时间 {{ d?.serverTime?.slice(11, 19) || '--:--:--' }}</span>
    </footer>
  </div>
</template>
<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { get } from '@/api/request'

const FORMAT_MAP = { 1: '积分编排赛', 2: '随机团团转', 3: '单循环(贝格尔表)', 4: '双循环(贝格尔表)', 5: '单败淘汰赛' }
const TS = { 0: '进行中 / 待录分', 1: '待对手确认', 2: '已确认完赛', 3: '成绩异议核验', 4: '本轮轮空' }
const PAGE_SIZE = 6

const route = useRoute(), router = useRouter()
const d = ref(null)
const page = ref(0)
const autoPage = ref(true)
const nowText = ref(dayjs().format('HH:mm:ss'))
const isFull = ref(false)

const ev = computed(() => d.value?.event)
const tables = computed(() => d.value?.tables || [])
const totalPages = computed(() => Math.max(1, Math.ceil(tables.value.length / PAGE_SIZE)))
const pageTables = computed(() => tables.value.slice(page.value * PAGE_SIZE, (page.value + 1) * PAGE_SIZE))
const topStandings = computed(() => (d.value?.standings || []).slice(0, 10))
const tickerList = computed(() => {
  const arr = d.value?.broadcasts || []
  if (arr.length) return arr
  return ['倡导健康绿色智力竞技 · 纯积分段位评定 · 扫码桌牌二维码即可录分与确认成绩']
})

const prevPage = () => { page.value = (page.value - 1 + totalPages.value) % totalPages.value }
const nextPage = () => { page.value = (page.value + 1) % totalPages.value }

async function load() {
  try {
    const r = await get(`/app/events/${route.params.id}/screen`, {}, { silent: true })
    d.value = r.data
    if (page.value >= totalPages.value) page.value = 0
  } catch { /* keep last snapshot on screen */ }
}

function toggleFull() {
  if (!document.fullscreenElement) {
    document.documentElement.requestFullscreen?.().then(() => { isFull.value = true }).catch(() => {})
  } else {
    document.exitFullscreen?.().then(() => { isFull.value = false }).catch(() => {})
  }
}

function exit() {
  if (document.fullscreenElement) document.exitFullscreen?.().catch(() => {})
  history.state?.back ? router.back() : router.replace(`/event/${route.params.id}`)
}

const onFsChange = () => { isFull.value = !!document.fullscreenElement }
let pollTimer, clockTimer, pageTimer

onMounted(() => {
  load()
  pollTimer = setInterval(load, 5000)
  clockTimer = setInterval(() => { nowText.value = dayjs().format('HH:mm:ss') }, 1000)
  pageTimer = setInterval(() => { if (autoPage.value && totalPages.value > 1) nextPage() }, 8000)
  document.addEventListener('fullscreenchange', onFsChange)
})
onUnmounted(() => {
  clearInterval(pollTimer)
  clearInterval(clockTimer)
  clearInterval(pageTimer)
  document.removeEventListener('fullscreenchange', onFsChange)
})
</script>
<style scoped>
.screen-root {
  position: fixed; inset: 0; width: 100vw; height: 100vh; z-index: 200;
  background: radial-gradient(circle at 15% 15%, #1f2230 0%, #0d0f15 55%, #07080c 100%);
  color: #f5f5f7; display: flex; flex-direction: column; overflow: hidden;
  font-family: -apple-system, BlinkMacSystemFont, 'SF Pro Display', 'PingFang SC', sans-serif;
}
.scr-head {
  display: flex; align-items: center; justify-content: space-between; gap: 16px;
  padding: 14px 24px; background: rgba(255, 255, 255, 0.04);
  border-bottom: 1px solid rgba(240, 200, 120, 0.22); flex-wrap: wrap;
}
.scr-left { display: flex; align-items: center; gap: 12px; min-width: 0; }
.badge-live {
  display: inline-flex; align-items: center; gap: 6px; padding: 4px 12px; border-radius: 999px;
  background: rgba(255, 59, 48, 0.18); border: 1px solid rgba(255, 69, 58, 0.5);
  color: #ff6961; font-size: 12px; font-weight: 700; letter-spacing: .5px; white-space: nowrap;
}
.badge-live.done { background: rgba(212, 168, 83, 0.18); border-color: rgba(245, 217, 168, 0.5); color: #f5d9a8; }
.badge-live .dot { width: 7px; height: 7px; border-radius: 50%; background: currentColor; box-shadow: 0 0 8px currentColor; }
.scr-title { margin: 0; font-size: clamp(18px, 2vw, 28px); font-weight: 700; color: #fff; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.scr-meta { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.pill { padding: 4px 10px; border-radius: 8px; background: rgba(255, 255, 255, 0.08); font-size: 13px; color: #d1d1d6; }
.pill.gold { background: rgba(212, 168, 83, 0.18); color: #f5d9a8; border: 1px solid rgba(245, 217, 168, 0.3); }
.pill b { color: #f5d9a8; }
.clock { font-size: 18px; font-weight: 700; font-variant-numeric: tabular-nums; color: #f5d9a8; padding: 0 6px; }
.act-btn {
  border: 1px solid rgba(245, 217, 168, 0.45); background: rgba(212, 168, 83, 0.18); color: #f5d9a8;
  border-radius: 8px; padding: 5px 12px; font-size: 12px; font-weight: 600; cursor: pointer;
}
.act-btn.ghost { background: transparent; border-color: rgba(255, 255, 255, 0.25); color: #d1d1d6; }

.scr-body {
  flex: 1; display: grid; grid-template-columns: 1.35fr 1fr; gap: 18px;
  padding: 18px 24px; min-height: 0; overflow: hidden;
}
@media (max-width: 900px) {
  .scr-body { grid-template-columns: 1fr; overflow-y: auto; }
}
.panel {
  background: rgba(28, 28, 34, 0.78); border: 1px solid rgba(245, 217, 168, 0.18);
  border-radius: 18px; padding: 16px 18px; display: flex; flex-direction: column; min-height: 0;
  backdrop-filter: blur(18px);
}
.panel-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 14px; gap: 10px; }
.ph-title { display: flex; align-items: baseline; gap: 10px; }
.ph-title span { font-size: 18px; font-weight: 700; color: #f5d9a8; }
.ph-title small { font-size: 12px; color: #98989f; }
.ph-ctrl { display: flex; align-items: center; gap: 8px; font-size: 12px; color: #aeaeb2; }
.auto-chk { display: inline-flex; align-items: center; gap: 4px; cursor: pointer; }
.pg-btn {
  width: 28px; height: 28px; border-radius: 7px; border: 1px solid rgba(255,255,255,.2);
  background: rgba(255,255,255,.06); color: #fff; font-size: 16px; cursor: pointer;
}
.pg-btn:disabled { opacity: .35; cursor: not-allowed; }
.pg-ind { font-variant-numeric: tabular-nums; min-width: 38px; text-align: center; }

.table-grid { flex: 1; display: grid; grid-template-columns: repeat(2, 1fr); gap: 14px; align-content: start; overflow-y: auto; }
@media (max-width: 600px) { .table-grid { grid-template-columns: 1fr; } }
.t-card {
  background: linear-gradient(145deg, rgba(255,255,255,.06), rgba(255,255,255,.02));
  border: 1px solid rgba(255,255,255,.1); border-radius: 14px; padding: 14px 16px;
}
.t-card.st-2 { border-color: rgba(48, 209, 88, 0.45); }
.t-card.st-1 { border-color: rgba(255, 159, 10, 0.5); }
.t-card.st-3 { border-color: rgba(255, 69, 58, 0.65); }
.t-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.t-no { font-size: 16px; font-weight: 700; color: #f5d9a8; }
.t-st { font-size: 11px; padding: 2px 8px; border-radius: 6px; background: rgba(255,255,255,.1); color: #d1d1d6; }
.t-card.st-2 .t-st { background: rgba(48,209,88,.18); color: #30d158; }
.t-card.st-1 .t-st { background: rgba(255,159,10,.2); color: #ff9f0a; }
.t-card.st-3 .t-st { background: rgba(255,69,58,.2); color: #ff6961; }
.t-row {
  display: flex; align-items: center; gap: 10px; padding: 8px 10px; border-radius: 9px;
  background: rgba(0, 0, 0, 0.25); margin-top: 6px;
}
.t-row.win { background: rgba(48, 209, 88, 0.16); }
.side-tag {
  width: 22px; height: 22px; border-radius: 6px; background: rgba(245, 217, 168, 0.22); color: #f5d9a8;
  font-size: 12px; font-weight: 700; display: inline-flex; align-items: center; justify-content: center; flex-shrink: 0;
}
.side-tag.b { background: rgba(10, 132, 255, 0.22); color: #64d2ff; }
.side-name { flex: 1; font-size: 15px; font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.side-score { font-size: 22px; font-weight: 700; font-variant-numeric: tabular-nums; min-width: 28px; text-align: right; }
.t-row.win .side-score { color: #30d158; }

.rk-table { flex: 1; display: flex; flex-direction: column; overflow-y: auto; }
.rk-row {
  display: flex; align-items: center; padding: 9px 10px; border-bottom: 1px solid rgba(255,255,255,.06);
  font-variant-numeric: tabular-nums; font-size: 15px;
}
.rk-row.rk-th { font-size: 12px; color: #98989f; border-bottom-color: rgba(245,217,168,.2); }
.rk-row.top3 { background: rgba(245, 217, 168, 0.06); }
.c-rk { width: 48px; }
.medal {
  font-style: normal; display: inline-flex; width: 26px; height: 26px; border-radius: 8px;
  align-items: center; justify-content: center; font-weight: 700; font-size: 13px; background: rgba(255,255,255,.1);
}
.medal.m1 { background: linear-gradient(135deg, #ffd60a, #d4941a); color: #1c1400; }
.medal.m2 { background: linear-gradient(135deg, #e5e5ea, #98989f); color: #1c1c1e; }
.medal.m3 { background: linear-gradient(135deg, #e2a46b, #a4642e); color: #fff; }
.c-nm { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-weight: 500; }
.c-num { width: 54px; text-align: right; }
.c-num.gold { color: #f5d9a8; font-size: 16px; }
.c-num.up { color: #30d158; }
.c-num.dn { color: #ff6961; }

.scr-empty { flex: 1; display: flex; align-items: center; justify-content: center; color: #8e8e93; font-size: 15px; padding: 40px 0; }
.scr-foot {
  display: flex; align-items: center; gap: 14px; padding: 10px 24px;
  background: rgba(0, 0, 0, 0.45); border-top: 1px solid rgba(245, 217, 168, 0.2); font-size: 13px;
}
.foot-tag { padding: 3px 10px; border-radius: 6px; background: linear-gradient(135deg, #d4a35a, #f5d9a8); color: #2b1d07; font-weight: 700; flex-shrink: 0; }
.ticker-wrap { flex: 1; overflow: hidden; white-space: nowrap; }
.ticker-text { display: inline-block; animation: marquee 26s linear infinite; }
.tick-item { margin-right: 48px; color: #e5e5ea; }
.foot-sync { color: #98989f; font-variant-numeric: tabular-nums; flex-shrink: 0; }
@keyframes marquee { 0% { transform: translateX(30%); } 100% { transform: translateX(-100%); } }
</style>
