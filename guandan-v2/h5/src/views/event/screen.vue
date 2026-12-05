<template>
  <div class="screen-root" :class="'mode-' + mode">
    <header class="scr-head">
      <div class="scr-left">
        <span class="badge-live" :class="{ done: ev?.status === 2 }">
          <i class="dot" />{{ ev?.status === 1 ? 'LIVE 实时投屏' : ev?.status === 2 ? '已完赛 · 终榜' : '赛前准备中' }}
        </span>
        <img src="/logo.png" alt="山城约掼" class="scr-logo" />
        <h1 class="scr-title">{{ ev?.name || '山城约掼竞技大屏' }}</h1>
      </div>

      <nav class="mode-tabs">
        <button v-for="m in MODES" :key="m.k" type="button" :class="{ on: mode === m.k }" @click="switchMode(m.k)">{{ m.n }}</button>
      </nav>

      <div class="scr-meta">
        <span class="pill">第 <b>{{ d?.round || 0 }}</b>/{{ ev?.totalRounds || '-' }} 轮</span>
        <span class="clock">{{ nowText }}</span>
        <button class="act-btn" @click="toggleFull">{{ isFull ? '退出全屏' : '全屏' }}</button>
        <button class="act-btn ghost" @click="exit">返回</button>
      </div>
    </header>

    <!-- 模式 1：综合榜（桌牌自动翻页 + 6因子总榜 / 团体榜） -->
    <main v-if="mode === 'board'" class="scr-body">
      <section class="panel tables-panel">
        <div class="panel-head">
          <div class="ph-title">
            <span>本轮对阵桌牌</span>
            <small>{{ ev?.baseName || '' }} · 共 {{ tables.length }} 桌 · {{ FORMAT_MAP[ev?.format] || '积分编排赛' }}</small>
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
              <span class="t-no">{{ t.tableNo }} 号桌 <em v-if="t.locked === 1" class="lk-ic">🔒</em></span>
              <span class="t-badges">
                <em v-if="t.penaltyA > 0" class="pen-b">A:{{ PEN_MAP[t.penaltyA] }}</em>
                <em v-if="t.penaltyB > 0" class="pen-b">B:{{ PEN_MAP[t.penaltyB] }}</em>
                <span class="t-st">{{ TS[t.status] || '待录分' }}</span>
              </span>
            </div>
            <div class="t-row" :class="{ win: t.status === 2 && t.scoreA > t.scoreB }">
              <span class="side-tag">A</span>
              <span class="side-name">{{ t.namesA || '待定' }}</span>
              <em v-if="t.levelA" class="lv-pill">{{ t.levelA }}级</em>
              <b class="side-score">{{ t.scoreA ?? '-' }}</b>
            </div>
            <div class="t-row" :class="{ win: t.status === 2 && t.scoreB > t.scoreA }">
              <span class="side-tag b">B</span>
              <span class="side-name">{{ t.status === 4 ? '本轮轮空' : (t.namesB || '待定') }}</span>
              <em v-if="t.levelB && t.status !== 4" class="lv-pill">{{ t.levelB }}级</em>
              <b class="side-score">{{ t.status === 4 ? '—' : (t.scoreB ?? '-') }}</b>
            </div>
          </div>
        </div>
        <div v-else class="scr-empty">尚未编排本轮对阵，请等待裁判员发布桌位</div>
      </section>

      <section class="panel rank-panel">
        <div class="panel-head">
          <div class="ph-title">
            <span>{{ rankMode === 'ind' ? '实时积分榜 TOP 10' : `团体榜 (前${pro.teamTopN || 2}对)` }}</span>
            <small>6 因子破同分 · 5s 同步</small>
          </div>
          <div class="rk-switch">
            <button type="button" :class="{ on: rankMode === 'ind' }" @click="rankMode = 'ind'">总榜</button>
            <button type="button" :class="{ on: rankMode === 'team' }" @click="rankMode = 'team'">团体</button>
          </div>
        </div>
        <div v-if="rankMode === 'ind'" class="rk-table">
          <div class="rk-row rk-th">
            <span class="c-rk">名次</span>
            <span class="c-nm">选手 / 队伍</span>
            <span class="c-num">场分</span>
            <span class="c-num">级差</span>
            <span class="c-num">升级</span>
            <span class="c-num">对手</span>
          </div>
          <div v-for="s in topStandings" :key="s.signupId" class="rk-row" :class="{ top3: s.rank <= 3 }">
            <span class="c-rk"><i :class="'medal m' + s.rank">{{ s.rank }}</i></span>
            <span class="c-nm">{{ s.name }}</span>
            <b class="c-num gold">{{ s.point }}</b>
            <span class="c-num" :class="s.net > 0 ? 'up' : s.net < 0 ? 'dn' : ''">{{ s.net > 0 ? '+' : '' }}{{ s.net }}</span>
            <span class="c-num">{{ s.score }}</span>
            <span class="c-num muted">{{ s.opponent ?? '-' }}</span>
          </div>
          <div v-if="!topStandings.length" class="scr-empty">暂无榜单数据</div>
        </div>
        <div v-else class="rk-table">
          <div class="rk-row rk-th">
            <span class="c-rk">名次</span>
            <span class="c-nm">单位 / 俱乐部</span>
            <span class="c-num">总分</span>
            <span class="c-num">级差</span>
            <span class="c-num">升级</span>
            <span class="c-num">对数</span>
          </div>
          <div v-for="t in (pro.teamStandings || []).slice(0, 10)" :key="t.unitName" class="rk-row" :class="{ top3: t.rank <= 3 }">
            <span class="c-rk"><i :class="'medal m' + t.rank">{{ t.rank }}</i></span>
            <span class="c-nm">{{ t.unitName }}</span>
            <b class="c-num gold">{{ t.point }}</b>
            <span class="c-num" :class="t.net > 0 ? 'up' : t.net < 0 ? 'dn' : ''">{{ t.net > 0 ? '+' : '' }}{{ t.net }}</span>
            <span class="c-num">{{ t.score }}</span>
            <span class="c-num muted">{{ t.counted }}/{{ t.pairCount }}</span>
          </div>
          <div v-if="!(pro.teamStandings || []).length" class="scr-empty">填写报名“所属单位”后自动生成团体榜</div>
        </div>
      </section>
    </main>

    <!-- 模式 2：现场签到墙（10 秒自动刷新） -->
    <main v-else-if="mode === 'checkin'" class="single-body ck-body">
      <div class="ck-top">
        <div class="ck-kpis">
          <div class="ck-card"><b>{{ ck.total || 0 }}</b><span>有效报名</span></div>
          <div class="ck-card ok"><b>{{ ck.checkedIn || 0 }}</b><span>已签到</span></div>
          <div class="ck-card wait"><b>{{ ck.unchecked || 0 }}</b><span>待签到</span></div>
          <div class="ck-card gold"><b>{{ ck.rate || 0 }}%</b><span>实时签到率</span></div>
        </div>
        <div v-if="eventQr" class="ck-qr">
          <img :src="eventQr" alt="赛事二维码" />
          <span>扫码查看赛事/查桌</span>
        </div>
      </div>
      <div class="panel" style="flex:1;min-height:0">
        <div class="panel-head">
          <div class="ph-title"><span>选手签到实时状态墙</span><small>绿色已签到 · 琥珀待检录 · 每 10 秒自动刷新</small></div>
        </div>
        <div v-if="(ck.tiles || []).length" class="tile-grid">
          <div v-for="p in ck.tiles" :key="p.id" class="tile" :class="p.checkedIn ? 'signed' : 'unsigned'">
            <span class="tl-no">{{ p.fixedNo }}</span>
            <b class="tl-nm">{{ p.name }}</b>
            <span class="tl-st">{{ p.checkedIn ? '已签到 ✓' : '待签到' }}</span>
          </div>
        </div>
        <div v-else class="scr-empty">暂无报名选手</div>
      </div>
    </main>

    <!-- 模式 3：赛场大屏倒计时 -->
    <main v-else-if="mode === 'timer'" class="single-body tm-body" :class="'tm-' + tm.theme">
      <div class="tm-stage">
        <div class="tm-label">{{ tm.title || `第 ${d?.round || 1} 轮比赛倒计时` }}</div>
        <div class="tm-clock" :class="[tm.size, { urgent: tm.remain > 0 && tm.remain <= 300, ended: tm.remain === 0 }]">
          {{ fmtClock(tm.remain) }}
        </div>
        <div class="tm-hint">{{ tm.remain === 0 ? '时间到！请完成当前副牌后停止开牌并确认成绩' : `本轮共 ${pro.dealsPerRound || ev?.dealsPerRound || 9} 副 · 剩余最后 5 分钟红灯闪烁提示` }}</div>
        <div class="tm-btns">
          <button type="button" class="big-btn primary" @click="toggleTimer">{{ tm.running ? '暂停计时' : '开始倒计时' }}</button>
          <button type="button" class="big-btn" @click="resetTimer">重置 ({{ tm.minutes }} 分)</button>
        </div>
      </div>
      <div class="tm-bar">
        <label>标题 <input v-model="tm.title" :placeholder="`第 ${d?.round || 1} 轮比赛倒计时`" /></label>
        <label>分钟 <input v-model.number="tm.minutes" type="number" min="1" max="180" style="width:68px" @change="resetTimer" /></label>
        <label>字号
          <select v-model="tm.size"><option value="sm">标准</option><option value="md">特大</option><option value="lg">巨幕</option></select>
        </label>
        <label>配色
          <select v-model="tm.theme"><option value="gold">流金</option><option value="emerald">翠绿</option><option value="crimson">绯红</option><option value="ice">冰蓝</option></select>
        </label>
        <label style="display:inline-flex;align-items:center;gap:4px;cursor:pointer">
          <input v-model="tm.sound" type="checkbox" style="margin:0" /> 提示音(5分/终了)
        </label>
        <span style="opacity:.65">快捷键: 1-5切屏 · 空格启停 · F全屏</span>
      </div>
    </main>

    <!-- 模式 4：现场抽奖大屏 -->
    <main v-else-if="mode === 'lottery'" class="scr-body lot-body">
      <section class="panel lot-stage">
        <div class="panel-head">
          <div class="ph-title">
            <span>现场幸运抽奖</span>
            <small>待抽池：选手 {{ lot.playerPoolCount || 0 }} 人 · 工作人员 {{ lot.workerPoolCount || 0 }} 人</small>
          </div>
          <button type="button" class="act-btn ghost" @click="loadLottery">刷新奖池</button>
        </div>
        <div class="prize-pills">
          <button v-for="it in lot.items || []" :key="it.id" type="button" class="pr-pill" :class="{ on: lotItemId === it.id }" @click="lotItemId = it.id">
            <b>{{ it.title }}</b>
            <span>{{ it.prizeName }}</span>
            <small>余 {{ Math.max(0, (it.totalQty || 0) - (it.drawnQty || 0)) }}/{{ it.totalQty }}</small>
          </button>
        </div>
        <div class="slot-box" :class="{ rolling: lotRolling }">
          <div class="slot-prize">{{ curPrize ? `${curPrize.title} · ${curPrize.prizeName}` : '请先在后台添加奖项' }}</div>
          <div class="slot-name">{{ slotText }}</div>
          <div v-if="slotSub" class="slot-sub">{{ slotSub }}</div>
        </div>
        <div class="tm-btns" style="align-items:center">
          <select v-model.number="lotCount" class="cnt-sel" :disabled="lotRolling">
            <option :value="1">每次抽 1 人</option><option :value="2">每次抽 2 人</option><option :value="3">每次抽 3 人</option><option :value="5">每次抽 5 人</option>
          </select>
          <button type="button" class="big-btn primary" :disabled="!curPrize || lotBusy" @click="toggleLottery">
            {{ lotRolling ? '立即停止开奖！' : `开始滚动抽奖 (${lotCount}人)` }}
          </button>
        </div>
        <div v-if="lotNote" class="lot-note">{{ lotNote }}</div>
      </section>

      <section class="panel">
        <div class="panel-head">
          <div class="ph-title"><span>中奖荣耀榜</span><small>共 {{ (lot.logs || []).length }} 位</small></div>
        </div>
        <div class="rk-table">
          <div v-for="w in lot.logs || []" :key="w.id" class="win-row">
            <span class="win-tag">{{ w.itemTitle }}</span>
            <div class="win-who"><b>{{ w.winnerName }}</b><small>{{ w.winnerRole }} · {{ w.winnerPhone }}</small></div>
            <span class="win-prize">{{ w.prizeName }}</span>
          </div>
          <div v-if="!(lot.logs || []).length" class="scr-empty">尚未开奖，点击左侧按钮开启幸运时刻</div>
        </div>
      </section>
    </main>

    <!-- 模式 5：开幕式资源投屏 -->
    <main v-else class="scr-body cer-body">
      <aside class="panel cer-nav">
        <div class="panel-head"><div class="ph-title"><span>开幕式流程素材</span><small>{{ resources.length }} 项</small></div></div>
        <div class="cer-list">
          <button v-for="r in resources" :key="r.id" type="button" class="cer-it" :class="{ on: curRes?.id === r.id }" @click="pickRes(r)">
            <b>{{ r.name }}</b>
            <small>{{ r.subtitle || ({ 1: '投屏图文', 2: '音频素材', 3: '视频素材', 4: '现场二维码' }[r.resType] || '素材') }}</small>
          </button>
        </div>
      </aside>
      <section class="panel cer-stage" :class="'cth-' + (curRes?.bgTheme || 'crimson')">
        <template v-if="curRes">
          <svg v-if="curRes.name?.includes('国旗') || curRes.name?.includes('升旗')" viewBox="0 0 30 20" class="flag-svg">
            <rect width="30" height="20" fill="#de2910" />
            <g fill="#ffde00">
              <polygon points="5,2 5.9,4.7 8.8,4.7 6.45,6.4 7.35,9.1 5,7.4 2.65,9.1 3.55,6.4 1.2,4.7 4.1,4.7" />
              <circle cx="10" cy="2" r="0.72" /><circle cx="12" cy="4" r="0.72" /><circle cx="12" cy="7" r="0.72" /><circle cx="10" cy="9" r="0.72" />
            </g>
          </svg>
          <h2 class="cer-title">{{ curRes.name }}</h2>
          <p v-if="curRes.subtitle" class="cer-sub">{{ curRes.subtitle }}</p>
          <div v-if="curRes.resType === 4 && resQr" class="cer-qr"><img :src="resQr" alt="扫码" /></div>
          <audio v-else-if="curRes.resType === 2 && curRes.mediaUrl" :src="curRes.mediaUrl" controls style="width:420px;max-width:90%" />
          <video v-else-if="curRes.resType === 3 && curRes.mediaUrl" :src="curRes.mediaUrl" controls style="max-width:90%;max-height:44vh;border-radius:12px" />
          <div v-if="curRes.content" class="cer-text">{{ curRes.content }}</div>
        </template>
        <div v-else class="scr-empty">暂无开幕式投屏素材</div>
      </section>
    </main>

    <footer class="scr-foot">
      <span class="foot-tag">成绩播报</span>
      <div class="ticker-wrap">
        <div class="ticker-text">
          <span v-for="(msg, i) in tickerList" :key="i" class="tick-item">{{ msg }}</span>
        </div>
      </div>
      <span class="foot-sync">同步 {{ d?.serverTime?.slice(11, 19) || nowText }}</span>
    </footer>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import dayjs from 'dayjs'
import QRCode from 'qrcode'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'

const MODES = [
  { k: 'board', n: '综合榜' },
  { k: 'checkin', n: '签到墙' },
  { k: 'timer', n: '倒计时' },
  { k: 'lottery', n: '现场抽奖' },
  { k: 'ceremony', n: '开幕式' }
]
const FORMAT_MAP = { 1: '积分编排赛', 2: '随机团团转', 3: '单循环(贝格尔)', 4: '双循环(贝格尔)', 5: '单败淘汰赛' }
const TS = { 0: '进行中 / 待录分', 1: '待对手确认', 2: '已确认完赛', 3: '成绩异议核验', 4: '本轮轮空' }
const PEN_MAP = { 1: '判负', 2: '弃权', 3: '犯规', 4: '轮空', 5: '违例', 6: '取消资格', 7: '警告' }
const PAGE_SIZE = 6

const route = useRoute(), router = useRouter()
const initMode = MODES.some(x => x.k === route.query.mode) ? String(route.query.mode) : 'board'
const mode = ref(initMode), rankMode = ref('ind')
const d = ref(null), pro = ref({}), ck = ref({}), lot = ref({}), resources = ref([])
const page = ref(0), autoPage = ref(true), nowText = ref(dayjs().format('HH:mm:ss')), isFull = ref(false)
const eventQr = ref(''), curRes = ref(null), resQr = ref('')

// 倒计时状态（含 Web Audio 温和提示音）
const tm = reactive({ title: '', minutes: 50, remain: 3000, running: false, size: 'md', theme: 'gold', sound: true, inited: false })
function playChime(times = 1, freq = 880) {
  if (!tm.sound) return
  try {
    const AC = window.AudioContext || window.webkitAudioContext
    if (!AC) return
    const ctx = new AC()
    for (let i = 0; i < times; i++) {
      const osc = ctx.createOscillator(), gain = ctx.createGain()
      osc.type = 'sine'; osc.frequency.value = freq
      gain.gain.setValueAtTime(0.18, ctx.currentTime + i * 0.28)
      gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + i * 0.28 + 0.24)
      osc.connect(gain); gain.connect(ctx.destination)
      osc.start(ctx.currentTime + i * 0.28); osc.stop(ctx.currentTime + i * 0.28 + 0.25)
    }
  } catch { /* ignore autoplay restriction */ }
}
const fmtClock = sec => {
  const s = Math.max(0, Math.floor(sec))
  const m = Math.floor(s / 60), r = s % 60
  return `${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`
}
function resetTimer() { tm.running = false; tm.remain = Math.max(1, Number(tm.minutes || 50)) * 60 }
function toggleTimer() { if (tm.remain <= 0) resetTimer(); tm.running = !tm.running }

// 抽奖状态
const lotItemId = ref(null), lotCount = ref(1), lotRolling = ref(false), lotBusy = ref(false)
const slotText = ref('等待开奖'), slotSub = ref(''), lotNote = ref('')
const curPrize = computed(() => (lot.value.items || []).find(x => x.id === lotItemId.value) || (lot.value.items || [])[0] || null)
let rollTimer = null

const ev = computed(() => d.value?.event)
const tables = computed(() => d.value?.tables || [])
const totalPages = computed(() => Math.max(1, Math.ceil(tables.value.length / PAGE_SIZE)))
const pageTables = computed(() => tables.value.slice(page.value * PAGE_SIZE, (page.value + 1) * PAGE_SIZE))
const topStandings = computed(() => ((pro.value?.standings?.length ? pro.value.standings : d.value?.standings) || []).slice(0, 10))
const tickerList = computed(() => {
  const arr = d.value?.broadcasts || []
  return arr.length ? arr : ['山城约掼专业赛事系统 · 倡导健康绿色智力竞技 · 纯积分段位评定 · 扫码桌牌二维码即可录分与确认成绩']
})
const prevPage = () => { page.value = (page.value - 1 + totalPages.value) % totalPages.value }
const nextPage = () => { page.value = (page.value + 1) % totalPages.value }

function switchMode(k) {
  mode.value = k
  router.replace({ query: k === 'board' ? {} : { mode: k } })
  if (k === 'checkin') loadCheckin()
  else if (k === 'lottery') loadLottery()
  else if (k === 'ceremony') loadResources()
}

async function loadBoard() {
  try {
    const [r1, r2] = await Promise.all([
      get(`/app/events/${route.params.id}/screen`, {}, { silent: true }),
      get(`/app/events/${route.params.id}/pro-standings`, {}, { silent: true })
    ])
    d.value = r1.data
    pro.value = r2.data || {}
    if (!tm.inited && (pro.value.roundMinutes || ev.value?.roundMinutes)) {
      tm.minutes = Number(pro.value.roundMinutes || ev.value.roundMinutes || 50)
      tm.remain = tm.minutes * 60
      tm.inited = true
    }
    if (page.value >= totalPages.value) page.value = 0
  } catch { /* keep snapshot */ }
}
async function loadCheckin() {
  try {
    ck.value = (await get(`/app/events/${route.params.id}/checkin-wall`, {}, { silent: true })).data || {}
    if (!eventQr.value) {
      eventQr.value = await QRCode.toDataURL(`${location.origin}${location.pathname}#/event/${route.params.id}`, { width: 160, margin: 1 })
    }
  } catch { /* ignore */ }
}
async function loadLottery() {
  try {
    lot.value = (await get(`/app/events/${route.params.id}/lottery-screen`, {}, { silent: true })).data || {}
    if (!lotItemId.value && lot.value.items?.length) lotItemId.value = lot.value.items[0].id
  } catch { /* ignore */ }
}
async function loadResources() {
  if (resources.value.length) return
  try {
    resources.value = (await get('/app/event-resources', {}, { silent: true })).data || []
    if (resources.value.length) await pickRes(resources.value[0])
  } catch { /* ignore */ }
}
async function pickRes(r) {
  curRes.value = r; resQr.value = ''
  if (r?.resType === 4) {
    const url = r.mediaUrl && r.mediaUrl.startsWith('http') ? r.mediaUrl : `${location.origin}${location.pathname}#${r.mediaUrl || '/event/' + route.params.id}`
    resQr.value = await QRCode.toDataURL(url, { width: 280, margin: 2 })
  }
}

async function toggleLottery() {
  if (!curPrize.value) return
  const pool = lot.value.candidates || []
  if (!lotRolling.value) {
    lotNote.value = ''
    if (!pool.length) { lotNote.value = '当前奖池为空，请先完成现场签到'; return }
    lotRolling.value = true
    rollTimer = setInterval(() => {
      const p = pool[Math.floor(Math.random() * pool.length)]
      slotText.value = p.name
      slotSub.value = `${p.role} · ${p.phone}`
    }, 65)
    return
  }
  clearInterval(rollTimer); rollTimer = null; lotRolling.value = false
  if (getToken()) {
    lotBusy.value = true
    try {
      const r = await post(`/app/referee/events/${route.params.id}/lottery/draw?itemId=${curPrize.value.id}&count=${lotCount.value}`, null, { silent: true })
      const ws = r.data || []
      if (ws.length) {
        slotText.value = ws.map(w => w.winnerName).join(' · ')
        slotSub.value = ws.length === 1 ? `${ws[0].winnerRole} · ${ws[0].winnerPhone} · 已落库` : `共 ${ws.length} 位中奖者 · 已落库`
        lotNote.value = `恭喜 ${ws.map(w => w.winnerName).join('、')} 获得「${ws[0].itemTitle} - ${ws[0].prizeName}」！`
        playChime(2, 1046)
      }
      await loadLottery()
      return
    } catch (e) {
      lotNote.value = `演示预览（正式落库需裁判账号或 PC 后台操作）`
    } finally { lotBusy.value = false }
  } else {
    lotNote.value = '当前为未登录大屏演示滚动；登录裁判账号或在 PC 编排台点击抽奖可正式记录中奖名单'
  }
}

function toggleFull() {
  if (!document.fullscreenElement) document.documentElement.requestFullscreen?.().then(() => { isFull.value = true }).catch(() => {})
  else document.exitFullscreen?.().then(() => { isFull.value = false }).catch(() => {})
}
function exit() {
  if (document.fullscreenElement) document.exitFullscreen?.().catch(() => {})
  history.state?.back ? router.back() : router.replace(`/event/${route.params.id}`)
}
const onFsChange = () => { isFull.value = !!document.fullscreenElement }
const onKeyDown = e => {
  if (['INPUT', 'TEXTAREA', 'SELECT'].includes(e.target?.tagName)) return
  if (e.key >= '1' && e.key <= '5') switchMode(MODES[Number(e.key) - 1].k)
  else if (e.key === 'f' || e.key === 'F') toggleFull()
  else if (e.code === 'Space') {
    if (mode.value === 'timer') { e.preventDefault(); toggleTimer() }
    else if (mode.value === 'lottery' && curPrize.value && !lotBusy.value) { e.preventDefault(); toggleLottery() }
  }
}
let pollTimer, ckTimer, clockTimer, pageTimer

onMounted(() => {
  loadBoard()
  if (mode.value === 'checkin') loadCheckin()
  if (mode.value === 'lottery') loadLottery()
  if (mode.value === 'ceremony') loadResources()
  pollTimer = setInterval(() => { if (mode.value === 'board') loadBoard() }, 5000)
  ckTimer = setInterval(() => { if (mode.value === 'checkin') loadCheckin(); if (mode.value === 'lottery' && !lotRolling.value) loadLottery() }, 10000)
  clockTimer = setInterval(() => {
    nowText.value = dayjs().format('HH:mm:ss')
    if (tm.running && tm.remain > 0) {
      tm.remain--
      if (tm.remain === 300) playChime(2, 784)
      if (tm.remain === 0) { tm.running = false; playChime(3, 1046) }
    }
  }, 1000)
  pageTimer = setInterval(() => { if (mode.value === 'board' && autoPage.value && totalPages.value > 1) nextPage() }, 8000)
  document.addEventListener('fullscreenchange', onFsChange)
  window.addEventListener('keydown', onKeyDown)
})
onUnmounted(() => {
  clearInterval(pollTimer); clearInterval(ckTimer); clearInterval(clockTimer); clearInterval(pageTimer); clearInterval(rollTimer)
  document.removeEventListener('fullscreenchange', onFsChange)
  window.removeEventListener('keydown', onKeyDown)
})
</script>

<style scoped>
.screen-root {
  position: fixed; inset: 0; width: 100vw; height: 100vh; z-index: 200;
  background: radial-gradient(circle at 15% 15%, #231f2e 0%, #0d0f15 55%, #07080c 100%);
  color: #f5f5f7; display: flex; flex-direction: column; overflow: hidden;
  font-family: -apple-system, BlinkMacSystemFont, 'SF Pro Display', 'PingFang SC', sans-serif;
}
.scr-head {
  display: flex; align-items: center; justify-content: space-between; gap: 12px;
  padding: 12px 22px; background: rgba(255, 255, 255, .04);
  border-bottom: 1px solid rgba(240, 200, 120, .24); flex-wrap: wrap;
}
.scr-left { display: flex; align-items: center; gap: 10px; min-width: 0; }
.scr-logo { width: 32px; height: 32px; border-radius: 8px; object-fit: cover; flex-shrink: 0; }
.badge-live {
  display: inline-flex; align-items: center; gap: 6px; padding: 3px 10px; border-radius: 999px;
  background: rgba(255, 59, 48, .18); border: 1px solid rgba(255, 69, 58, .5);
  color: #ff6961; font-size: 11.5px; font-weight: 700; white-space: nowrap;
}
.badge-live.done { background: rgba(212, 168, 83, .18); border-color: rgba(245, 217, 168, .5); color: #f5d9a8; }
.badge-live .dot { width: 7px; height: 7px; border-radius: 50%; background: currentColor; box-shadow: 0 0 8px currentColor; }
.scr-title { margin: 0; font-size: clamp(16px, 1.7vw, 24px); font-weight: 700; color: #fff; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 340px; }
.mode-tabs { display: flex; gap: 4px; background: rgba(255, 255, 255, .06); padding: 3px; border-radius: 10px; border: 1px solid rgba(245, 217, 168, .18); overflow-x: auto; max-width: 100%; scrollbar-width: none; }
.t-badges { display: inline-flex; align-items: center; gap: 5px; }
.pen-b { font-style: normal; font-size: 10.5px; font-weight: 700; color: #fecaca; background: rgba(220,38,38,.55); padding: 1px 6px; border-radius: 5px; }
.lk-ic { font-style: normal; font-size: 12px; opacity: .8; }
.cnt-sel { height: 46px; border-radius: 999px; border: 1px solid rgba(245,217,168,.45); background: rgba(0,0,0,.45); color: #fde68a; font-size: 14px; font-weight: 700; padding: 0 16px; }
.mode-tabs button {
  border: none; background: transparent; color: #cbd5e1; font-size: 13px; font-weight: 600;
  padding: 5px 13px; border-radius: 7px; cursor: pointer; transition: all .15s; white-space: nowrap;
}
.mode-tabs button.on { background: linear-gradient(135deg, #c81e1e, #991b1b); color: #fef3c7; box-shadow: 0 2px 8px rgba(200, 30, 30, .4); }
.scr-meta { display: flex; align-items: center; gap: 8px; }
.pill { padding: 4px 10px; border-radius: 8px; background: rgba(255, 255, 255, .08); font-size: 12.5px; color: #d1d1d6; }
.pill b { color: #f5d9a8; }
.clock { font-size: 17px; font-weight: 700; font-variant-numeric: tabular-nums; color: #f5d9a8; padding: 0 4px; }
.act-btn { border: 1px solid rgba(245, 217, 168, .45); background: rgba(212, 168, 83, .18); color: #f5d9a8; border-radius: 8px; padding: 5px 11px; font-size: 12px; font-weight: 600; cursor: pointer; }
.act-btn.ghost { background: transparent; border-color: rgba(255, 255, 255, .25); color: #d1d1d6; }

.scr-body { flex: 1; display: grid; grid-template-columns: 1.3fr 1fr; gap: 16px; padding: 16px 22px; min-height: 0; overflow: hidden; }
.single-body { flex: 1; display: flex; flex-direction: column; gap: 14px; padding: 16px 22px; min-height: 0; overflow: hidden; }
@media (max-width: 900px) { .scr-body { grid-template-columns: 1fr; overflow-y: auto; } }
.panel { background: rgba(28, 28, 34, .8); border: 1px solid rgba(245, 217, 168, .18); border-radius: 18px; padding: 15px 18px; display: flex; flex-direction: column; min-height: 0; backdrop-filter: blur(18px); }
.panel-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; gap: 10px; }
.ph-title { display: flex; align-items: baseline; gap: 10px; flex-wrap: wrap; }
.ph-title span { font-size: 17px; font-weight: 700; color: #f5d9a8; }
.ph-title small { font-size: 12px; color: #98989f; }
.ph-ctrl { display: flex; align-items: center; gap: 8px; font-size: 12px; color: #aeaeb2; }
.auto-chk { display: inline-flex; align-items: center; gap: 4px; cursor: pointer; }
.pg-btn { width: 26px; height: 26px; border-radius: 7px; border: 1px solid rgba(255,255,255,.2); background: rgba(255,255,255,.06); color: #fff; font-size: 15px; cursor: pointer; }
.pg-btn:disabled { opacity: .35; }
.pg-ind { font-variant-numeric: tabular-nums; min-width: 36px; text-align: center; }

.table-grid { flex: 1; display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; align-content: start; overflow-y: auto; }
@media (max-width: 600px) { .table-grid { grid-template-columns: 1fr; } }
.t-card { background: linear-gradient(145deg, rgba(255,255,255,.06), rgba(255,255,255,.02)); border: 1px solid rgba(255,255,255,.1); border-radius: 14px; padding: 12px 14px; }
.t-card.st-2 { border-color: rgba(48, 209, 88, .45); } .t-card.st-1 { border-color: rgba(255, 159, 10, .5); } .t-card.st-3 { border-color: rgba(255, 69, 58, .65); }
.t-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.t-no { font-size: 15px; font-weight: 700; color: #f5d9a8; }
.t-st { font-size: 11px; padding: 2px 8px; border-radius: 6px; background: rgba(255,255,255,.1); color: #d1d1d6; }
.t-card.st-2 .t-st { background: rgba(48,209,88,.18); color: #30d158; }
.t-row { display: flex; align-items: center; gap: 8px; padding: 7px 10px; border-radius: 9px; background: rgba(0, 0, 0, .25); margin-top: 5px; }
.t-row.win { background: rgba(48, 209, 88, .16); }
.side-tag { width: 22px; height: 22px; border-radius: 6px; background: rgba(245, 217, 168, .22); color: #f5d9a8; font-size: 12px; font-weight: 700; display: inline-flex; align-items: center; justify-content: center; flex-shrink: 0; }
.side-tag.b { background: rgba(10, 132, 255, .22); color: #64d2ff; }
.side-name { flex: 1; font-size: 14.5px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.lv-pill { font-style: normal; font-size: 11px; color: #fde68a; background: rgba(200, 30, 30, .45); padding: 1px 6px; border-radius: 4px; }
.side-score { font-size: 21px; font-weight: 700; font-variant-numeric: tabular-nums; min-width: 26px; text-align: right; }
.t-row.win .side-score { color: #30d158; }

.rk-switch { display: flex; gap: 4px; background: rgba(255,255,255,.06); padding: 2px; border-radius: 7px; }
.rk-switch button { border: none; background: transparent; color: #94a3b8; font-size: 12px; padding: 3px 10px; border-radius: 5px; cursor: pointer; }
.rk-switch button.on { background: rgba(245, 217, 168, .22); color: #fde68a; font-weight: 700; }
.rk-table { flex: 1; display: flex; flex-direction: column; overflow-y: auto; }
.rk-row { display: flex; align-items: center; padding: 9px 8px; border-bottom: 1px solid rgba(255,255,255,.06); font-variant-numeric: tabular-nums; font-size: 14.5px; }
.rk-row.rk-th { font-size: 12px; color: #98989f; border-bottom-color: rgba(245,217,168,.2); }
.rk-row.top3 { background: rgba(245, 217, 168, .06); }
.c-rk { width: 42px; }
.medal { font-style: normal; display: inline-flex; width: 25px; height: 25px; border-radius: 8px; align-items: center; justify-content: center; font-weight: 700; font-size: 12.5px; background: rgba(255,255,255,.1); }
.medal.m1 { background: linear-gradient(135deg, #ffd60a, #d4941a); color: #1c1400; }
.medal.m2 { background: linear-gradient(135deg, #e5e5ea, #98989f); color: #1c1c1e; }
.medal.m3 { background: linear-gradient(135deg, #e2a46b, #a4642e); color: #fff; }
.c-nm { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.c-num { width: 48px; text-align: right; }
.c-num.gold { color: #f5d9a8; font-size: 15.5px; } .c-num.up { color: #30d158; } .c-num.dn { color: #ff6961; } .c-num.muted { color: #9ca3af; font-size: 13px; }

/* 签到墙 */
.ck-top { display: flex; gap: 14px; align-items: stretch; }
.ck-kpis { flex: 1; display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; }
.ck-card { background: rgba(28,28,34,.85); border: 1px solid rgba(255,255,255,.12); border-radius: 16px; display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 14px; }
.ck-card b { font-size: clamp(28px, 3.6vw, 48px); font-variant-numeric: tabular-nums; }
.ck-card span { font-size: 13px; color: #9ca3af; margin-top: 2px; }
.ck-card.ok { border-color: rgba(48,209,88,.45); } .ck-card.ok b { color: #30d158; }
.ck-card.wait { border-color: rgba(255,159,10,.45); } .ck-card.wait b { color: #ff9f0a; }
.ck-card.gold { border-color: rgba(245,217,168,.5); } .ck-card.gold b { color: #fde68a; }
.ck-qr { background: #fff; color: #1e293b; border-radius: 14px; padding: 8px 10px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 2px; font-size: 11px; font-weight: 600; }
.ck-qr img { width: 82px; height: 82px; }
.tile-grid { flex: 1; overflow-y: auto; display: grid; grid-template-columns: repeat(auto-fill, minmax(156px, 1fr)); gap: 10px; align-content: start; }
.tile { border-radius: 12px; padding: 11px 12px; display: flex; flex-direction: column; gap: 4px; border: 1px solid transparent; }
.tile.signed { background: rgba(16, 185, 129, .18); border-color: rgba(52, 211, 153, .55); }
.tile.unsigned { background: rgba(245, 158, 11, .12); border-color: rgba(251, 191, 36, .35); }
.tl-no { font-size: 11px; opacity: .75; } .tl-nm { font-size: 15px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.tl-st { font-size: 11.5px; font-weight: 700; }
.tile.signed .tl-st { color: #34d399; } .tile.unsigned .tl-st { color: #fbbf24; }

/* 倒计时 */
.tm-body { justify-content: center; align-items: center; }
.tm-stage { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 16px; text-align: center; }
.tm-label { font-size: clamp(22px, 2.8vw, 38px); font-weight: 700; color: #e2e8f0; letter-spacing: 2px; }
.tm-clock { font-weight: 900; font-variant-numeric: tabular-nums; line-height: 1; letter-spacing: 6px; text-shadow: 0 8px 36px rgba(0,0,0,.5); }
.tm-clock.sm { font-size: clamp(72px, 12vw, 140px); }
.tm-clock.md { font-size: clamp(96px, 17vw, 210px); }
.tm-clock.lg { font-size: clamp(120px, 22vw, 280px); }
.tm-gold .tm-clock { color: #fde68a; } .tm-emerald .tm-clock { color: #34d399; } .tm-crimson .tm-clock { color: #f87171; } .tm-ice .tm-clock { color: #7dd3fc; }
.tm-clock.urgent { color: #ff453a !important; animation: pulse 1s infinite; }
.tm-clock.ended { color: #ef4444 !important; }
@keyframes pulse { 0%, 100% { opacity: 1; } 50% { opacity: .55; } }
.tm-hint { font-size: 15px; color: #94a3b8; }
.tm-btns { display: flex; gap: 14px; justify-content: center; margin-top: 8px; }
.big-btn { border: 1px solid rgba(255,255,255,.3); background: rgba(255,255,255,.08); color: #fff; font-size: 16px; font-weight: 700; padding: 12px 28px; border-radius: 999px; cursor: pointer; }
.big-btn.primary { border-color: #fde68a; background: linear-gradient(135deg, #c81e1e, #991b1b); color: #fef3c7; box-shadow: 0 8px 24px rgba(200,30,30,.45); }
.big-btn:disabled { opacity: .4; cursor: not-allowed; }
.tm-bar { display: flex; gap: 14px; flex-wrap: wrap; justify-content: center; background: rgba(255,255,255,.06); padding: 10px 18px; border-radius: 12px; font-size: 12.5px; color: #cbd5e1; }
.tm-bar input, .tm-bar select { margin-left: 6px; background: rgba(0,0,0,.35); border: 1px solid rgba(255,255,255,.2); color: #fff; border-radius: 6px; padding: 3px 8px; }

/* 现场抽奖 */
.prize-pills { display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
.pr-pill { border: 1px solid rgba(245,217,168,.25); background: rgba(255,255,255,.05); color: #e2e8f0; border-radius: 12px; padding: 8px 14px; display: flex; flex-direction: column; align-items: flex-start; gap: 2px; cursor: pointer; }
.pr-pill.on { border-color: #fde047; background: rgba(200,30,30,.32); color: #fef3c7; }
.pr-pill small { font-size: 11px; color: #fde68a; }
.slot-box {
  flex: 1; min-height: 200px; border-radius: 20px; border: 2px solid rgba(253,224,71,.55);
  background: radial-gradient(circle, rgba(185,28,28,.45) 0%, rgba(40,10,12,.75) 100%);
  display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 12px; padding: 24px;
}
.slot-box.rolling { box-shadow: 0 0 42px rgba(253,224,71,.38); }
.slot-prize { font-size: 18px; color: #fde68a; letter-spacing: 2px; }
.slot-name { font-size: clamp(42px, 6vw, 84px); font-weight: 900; color: #fff; text-shadow: 0 6px 24px rgba(0,0,0,.5); }
.slot-sub { font-size: 16px; color: #fecaca; }
.lot-note { text-align: center; font-size: 12.5px; color: #fde68a; margin-top: 10px; }
.win-row { display: flex; align-items: center; gap: 10px; padding: 10px 8px; border-bottom: 1px solid rgba(255,255,255,.08); }
.win-tag { background: linear-gradient(135deg, #eab308, #b45309); color: #1c1400; font-size: 11.5px; font-weight: 800; padding: 2px 8px; border-radius: 6px; }
.win-who { flex: 1; display: flex; flex-direction: column; }
.win-who small { font-size: 11px; color: #94a3b8; }
.win-prize { font-size: 12.5px; color: #fde68a; }

/* 开幕式 */
.cer-body { grid-template-columns: 280px 1fr; }
.cer-list { flex: 1; overflow-y: auto; display: flex; flex-direction: column; gap: 8px; }
.cer-it { text-align: left; border: 1px solid rgba(255,255,255,.12); background: rgba(255,255,255,.04); color: #e2e8f0; border-radius: 10px; padding: 10px 12px; display: flex; flex-direction: column; gap: 3px; cursor: pointer; }
.cer-it.on { border-color: #fde68a; background: rgba(185,28,28,.38); color: #fef3c7; }
.cer-it small { font-size: 11px; opacity: .75; }
.cer-stage { align-items: center; justify-content: center; text-align: center; gap: 14px; overflow-y: auto; padding: 28px 40px; }
.cth-crimson { background: radial-gradient(circle at 50% 25%, #b91c1c 0%, #7f1d1d 60%, #3b0a0a 100%); }
.cth-obsidian { background: radial-gradient(circle at 50% 25%, #27272a 0%, #111114 65%, #050507 100%); }
.cth-gold { background: radial-gradient(circle at 50% 25%, #92400e 0%, #5c2808 65%, #261004 100%); }
.cth-navy { background: radial-gradient(circle at 50% 25%, #1e3a8a 0%, #0f172a 65%, #060b16 100%); }
.flag-svg { width: 320px; height: 213px; border: 2px solid rgba(253,230,138,.65); border-radius: 6px; box-shadow: 0 12px 32px rgba(0,0,0,.45); }
.cer-title { margin: 0; font-size: clamp(28px, 3.6vw, 48px); color: #fef3c7; letter-spacing: 3px; font-family: "STKaiti", "KaiTi", "Songti SC", serif; }
.cer-sub { margin: 0; font-size: 18px; color: #fde68a; }
.cer-text { font-size: clamp(16px, 1.8vw, 24px); line-height: 1.85; white-space: pre-wrap; text-align: left; max-width: 860px; background: rgba(0,0,0,.24); border: 1px solid rgba(253,230,138,.3); border-radius: 14px; padding: 20px 28px; max-height: 48vh; overflow-y: auto; }
.cer-qr { background: #fff; padding: 14px; border-radius: 14px; } .cer-qr img { width: 230px; height: 230px; display: block; }

.scr-empty { flex: 1; display: flex; align-items: center; justify-content: center; color: #8e8e93; font-size: 15px; padding: 36px 0; }
.scr-foot { display: flex; align-items: center; gap: 14px; padding: 9px 22px; background: rgba(0,0,0,.45); border-top: 1px solid rgba(245,217,168,.2); font-size: 12.5px; }
.foot-tag { padding: 3px 10px; border-radius: 6px; background: linear-gradient(135deg, #d4a35a, #f5d9a8); color: #2b1d07; font-weight: 700; flex-shrink: 0; }
.ticker-wrap { flex: 1; overflow: hidden; white-space: nowrap; }
.ticker-text { display: inline-block; animation: marquee 26s linear infinite; }
.tick-item { margin-right: 48px; color: #e5e5ea; }
.foot-sync { color: #98989f; font-variant-numeric: tabular-nums; flex-shrink: 0; }
@keyframes marquee { 0% { transform: translateX(30%); } 100% { transform: translateX(-100%); } }
</style>
