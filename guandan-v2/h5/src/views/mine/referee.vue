<template>
  <div class="page no-tab ref-page">
    <NavBar title="裁判工作台">
      <template #right>
        <div style="display:flex;align-items:center;gap:12px">
          <span style="font-size:12px;font-weight:700;color:#4338ca" @click="$router.push('/ai?scene=referee')">AI查判罚</span>
          <van-icon v-if="curId" name="tv-o" size="20" color="var(--ios-red)" @click="openScreen('board')" />
        </div>
      </template>
    </NavBar>

    <van-loading v-if="initLoading" size="24" vertical style="padding:60px 0">加载执裁赛事...</van-loading>

    <template v-else-if="list.length">
      <!-- 赛事切换胶囊 -->
      <div class="ev-pills">
        <div v-for="item in list" :key="item.event.id" class="ev-pill" :class="{ on: curId === item.event.id }" @click="pickEvent(item.event.id)">
          <span class="ellipsis">{{ item.event.name }}</span>
          <small>{{ item.role }} · {{ item.startTable }}~{{ item.endTable >= 99 ? '全' : item.endTable }}桌</small>
        </div>
      </div>

      <!-- 顶部概览 -->
      <div v-if="board.event" class="hero-strip">
        <div class="hs-title">{{ board.event.name }}</div>
        <div class="hs-meta">
          <span>{{ board.event.baseName || '合作基地' }}</span>
          <span>第 {{ board.event.currentRound || 0 }}/{{ board.event.totalRounds || '-' }} 轮</span>
          <span>负责：{{ board.myRange }}</span>
          <span>待确认 {{ board.pending || 0 }} 桌</span>
        </div>
      </div>

      <van-tabs v-model:active="tab" sticky color="#c81e1e" title-active-color="#c81e1e">
        <!-- Tab 1: 对阵录分 -->
        <van-tab title="对阵录分" name="tables">
          <div v-if="board.event?.currentRound" class="rd-bar">
            <span v-for="r in board.event.currentRound" :key="r" class="rd-chip" :class="{ on: round === r }" @click="round = r; loadBoard()">第 {{ r }} 轮</span>
            <van-icon name="replay" class="rd-ref" @click="loadBoard" />
          </div>
          <div v-if="board.tables?.length" class="t-list">
            <div v-for="t in board.tables" :key="t.id" class="card t-card" :class="'s' + t.status">
              <div class="t-hd">
                <b>{{ t.tableNo }} 号桌</b>
                <div class="t-tags">
                  <van-tag v-if="t.locked === 1" plain type="default">已锁</van-tag>
                  <van-tag v-if="t.penaltyA > 0" type="danger">A:{{ PEN[t.penaltyA] }}</van-tag>
                  <van-tag v-if="t.penaltyB > 0" type="danger">B:{{ PEN[t.penaltyB] }}</van-tag>
                  <van-tag :type="ST_TYPE[t.status]">{{ ST_TEXT[t.status] || '待录分' }}</van-tag>
                </div>
              </div>
              <div class="t-side" :class="{ win: t.status === 2 && t.scoreA > t.scoreB }">
                <span class="s-tag">A</span>
                <span class="s-nm ellipsis">{{ t.namesA || '待补位' }}</span>
                <em v-if="t.levelA" class="s-lv">{{ t.levelA }}级</em>
                <b class="s-sc">{{ t.scoreA ?? '-' }}</b>
              </div>
              <div class="t-side" :class="{ win: t.status === 2 && t.scoreB > t.scoreA }">
                <span class="s-tag b">B</span>
                <span class="s-nm ellipsis">{{ t.status === 4 ? '轮空' : (t.namesB || '待补位') }}</span>
                <em v-if="t.levelB && t.status !== 4" class="s-lv">{{ t.levelB }}级</em>
                <b class="s-sc">{{ t.status === 4 ? '—' : (t.scoreB ?? '-') }}</b>
              </div>
              <div class="t-ft">
                <span class="footnote ellipsis">{{ t.remark || '点击右侧录入或改判' }}</span>
                <div class="t-btns">
                  <van-button v-if="t.locked === 1 && board.event?.status < 2" size="mini" plain type="warning" @click="unlockTable(t)">解锁</van-button>
                  <van-button v-if="t.status !== 4 && board.event?.status < 2" size="mini" type="primary" color="#c81e1e" @click="openJudge(t)">{{ t.status === 2 ? '改判' : '录分' }}</van-button>
                </div>
              </div>
            </div>
          </div>
          <van-empty v-else description="当前轮次暂无分派桌次，可在「办赛工具」中编排下一轮" />
        </van-tab>

        <!-- Tab 2: 现场签到 -->
        <van-tab :title="`签到(${board.checkin?.checkedIn || 0}/${board.checkin?.total || 0})`" name="checkin">
          <div class="card ck-kpi">
            <div><b>{{ board.checkin?.total || 0 }}</b><span>总报名</span></div>
            <div class="ok"><b>{{ board.checkin?.checkedIn || 0 }}</b><span>已签到</span></div>
            <div class="warn"><b>{{ board.checkin?.unchecked || 0 }}</b><span>未签到</span></div>
            <div><b>{{ board.checkin?.rate || 0 }}%</b><span>签到率</span></div>
          </div>
          <div class="ck-bar">
            <van-search v-model="ckKw" placeholder="搜索编号/姓名/单位" shape="round" style="flex:1;padding:0;background:transparent" />
            <van-button size="small" round type="success" @click="checkinAll">全员签到</van-button>
          </div>
          <div class="card ck-list">
            <div v-for="p in filteredCheckin" :key="p.id" class="ck-row" @click="toggleCheckin(p)">
              <span class="ck-no">{{ p.fixedNo }}</span>
              <div class="ck-info">
                <div class="ellipsis"><b>{{ p.name }}</b></div>
                <div class="footnote ellipsis">{{ p.unitName || '个人报名' }} · {{ p.phone }}</div>
              </div>
              <van-button size="mini" round :type="p.checkedIn ? 'success' : 'default'" :plain="!p.checkedIn">
                {{ p.checkedIn ? '已签到' : '点击签到' }}
              </van-button>
            </div>
            <van-empty v-if="!filteredCheckin.length" :image-size="64" description="无匹配选手" />
          </div>
        </van-tab>

        <!-- Tab 3: 实时榜单 -->
        <van-tab title="实时榜单" name="rank">
          <div class="segment" style="margin:12px 16px 10px">
            <div :class="{ on: rkMode === 'ind' }" @click="rkMode = 'ind'">6 因子总榜</div>
            <div :class="{ on: rkMode === 'team' }" @click="rkMode = 'team'">团体榜(前{{ board.event?.teamTopN || 2 }}对)</div>
          </div>
          <div class="card rk-box">
            <div v-if="rkMode === 'ind'">
              <div class="rk-row th"><span class="w1">#</span><span class="wf">选手/搭档</span><span class="wn">场分</span><span class="wn">级差</span><span class="wn">升级</span><span class="wn">对手</span></div>
              <div v-for="r in board.standings || []" :key="r.signupId" class="rk-row">
                <span class="w1"><i class="rk-b" :class="'b' + r.rank">{{ r.rank }}</i></span>
                <span class="wf ellipsis">{{ r.name }}</span>
                <b class="wn red">{{ r.point }}</b>
                <span class="wn">{{ r.net > 0 ? '+' + r.net : r.net }}</span>
                <span class="wn">{{ r.score }}</span>
                <span class="wn">{{ r.opponent }}</span>
              </div>
            </div>
            <div v-else>
              <div class="rk-row th"><span class="w1">#</span><span class="wf">单位/俱乐部</span><span class="wn">总分</span><span class="wn">级差</span><span class="wn">升级</span><span class="wn">对数</span></div>
              <div v-for="r in board.teamStandings || []" :key="r.unitName" class="rk-row">
                <span class="w1"><i class="rk-b" :class="'b' + r.rank">{{ r.rank }}</i></span>
                <span class="wf ellipsis">{{ r.unitName }}</span>
                <b class="wn red">{{ r.point }}</b>
                <span class="wn">{{ r.net > 0 ? '+' + r.net : r.net }}</span>
                <span class="wn">{{ r.score }}</span>
                <span class="wn">{{ r.counted }}/{{ r.pairCount }}</span>
              </div>
              <van-empty v-if="!(board.teamStandings || []).length" :image-size="64" description="暂无团体单位数据" />
            </div>
          </div>
        </van-tab>

        <!-- Tab 4: 办赛工具 -->
        <van-tab title="办赛工具" name="ops">
          <div style="padding:12px 16px;display:flex;flex-direction:column;gap:12px">
            <van-button block round type="primary" color="linear-gradient(135deg,#dc2626,#991b1b)" :disabled="board.event?.status >= 2" @click="arrangeNext">
              一键编排第 {{ (board.event?.currentRound || 0) + 1 }} 轮
            </van-button>
            <van-cell-group inset style="margin:0">
              <van-cell icon="tv-o" title="综合榜单投屏大屏" label="桌牌自动翻页 + 6因子/团体实时榜" is-link @click="openScreen('board')" />
              <van-cell icon="checked" title="签到墙投屏大屏" label="10 秒自动刷新 · 红绿状态墙" is-link @click="openScreen('checkin')" />
              <van-cell icon="clock-o" title="赛场倒计时大屏" :label="`默认 ${board.event?.roundMinutes || 50} 分钟 · 可调字体与配色`" is-link @click="openScreen('timer')" />
              <van-cell icon="gift-o" title="现场抽奖大屏" label="自动同步已签到选手与工作人员池" is-link @click="openScreen('lottery')" />
              <van-cell icon="flag-o" title="开幕式资源投屏" label="国旗 / 国歌 / 宣誓词 / 规则 / 承诺书" is-link @click="openScreen('ceremony')" />
              <van-cell icon="warning-o" title="查本轮同单位对战冲突" label="检测同俱乐部/单位是否同桌相碰" is-link @click="checkConflicts" />
              <van-cell icon="chat-o" title="AI 裁判判罚秒查" label="国标试行 vs 国际版 39 条双口径实时对照" is-link to="/ai?scene=referee" />
              <van-cell icon="share-o" title="复制实时战报链接" label="发送至微信群供选手实时查桌查分" is-link @click="copyLiveUrl" />
            </van-cell-group>
          </div>
        </van-tab>
      </van-tabs>
    </template>

    <div v-else class="empty-box">
      <van-empty description="您暂未绑定执裁或主办赛事" />
      <p class="footnote" style="text-align:center;padding:0 28px;line-height:1.6">
        赛事管理员在 PC 后台「编排计分 → 工作人员」中绑定您的会员 ID，或您入驻成为合作基地馆长 / 俱乐部负责人后，即可在此使用「一部手机办赛」。
      </p>
      <div style="display:flex;gap:10px;justify-content:center;margin-top:16px">
        <van-button round size="small" type="primary" plain to="/event">去赛事广场</van-button>
        <van-button round size="small" type="primary" to="/mine/join">入驻合作</van-button>
      </div>
    </div>

    <!-- 手机端专业录分弹窗 -->
    <van-popup v-model:show="jg.show" position="bottom" round closeable :style="{ maxHeight: '88vh', padding: '16px 14px 24px', overflowY: 'auto' }">
      <div class="jg-hd">第 {{ round }} 轮 · {{ jg.t?.tableNo }} 号桌录分</div>
      <div v-if="jg.t?.locked === 1" class="lock-tip">
        <span>该桌已锁定，修改前需先解锁</span>
        <van-button size="mini" type="warning" @click="unlockInPopup">立即解锁</van-button>
      </div>
      <div class="jg-vs">
        <span class="ellipsis">A：{{ jg.t?.namesA }}</span>
        <b>{{ previewScore[0] }} : {{ previewScore[1] }}</b>
        <span class="ellipsis">B：{{ jg.t?.namesB }}</span>
      </div>

      <div class="segment" style="margin:10px 0">
        <div :class="{ on: jg.mode === 'level' }" @click="jg.mode = 'level'">级数 (2~A+)</div>
        <div :class="{ on: jg.mode === 'deals' }" @click="jg.mode = 'deals'">逐副 (6分制)</div>
        <div :class="{ on: jg.mode === 'total' }" @click="jg.mode = 'total'">直接小分</div>
      </div>

      <template v-if="jg.mode === 'level'">
        <div class="lbl">A 方级数（打过A选A+）</div>
        <div class="lv-grid"><button v-for="lv in LEVELS" :key="'a' + lv" type="button" :class="{ on: jg.levelA === lv }" @click="jg.levelA = lv">{{ lv }}</button></div>
        <div class="lbl">B 方级数（打过A选A+）</div>
        <div class="lv-grid"><button v-for="lv in LEVELS" :key="'b' + lv" type="button" :class="{ on: jg.levelB === lv }" @click="jg.levelB = lv">{{ lv }}</button></div>
      </template>
      <template v-else-if="jg.mode === 'deals'">
        <div v-for="(d, i) in jg.deals" :key="i" style="display:flex;align-items:center;gap:6px;margin-bottom:6px;font-size:12px">
          <span style="width:42px;color:var(--ios-text-2)">第{{ i + 1 }}副</span>
          <button type="button" class="mini-tg" :class="{ on: d.w === 'A' }" @click="d.w = 'A'">A胜</button>
          <button type="button" class="mini-tg" :class="{ on: d.w === 'B' }" @click="d.w = 'B'">B胜</button>
          <select v-model.number="d.t" style="flex:1;height:28px;border-radius:6px;border:1px solid var(--ios-sep);background:var(--ios-card);color:var(--ios-text);padding:0 6px">
            <option :value="1">双上 (6:0)</option><option :value="2">头+三 (5:1)</option><option :value="3">头+末 (4:2)</option>
          </select>
          <van-icon name="delete-o" color="#dc2626" size="16" @click="jg.deals.splice(i, 1)" />
        </div>
        <van-button size="mini" plain type="primary" icon="plus" @click="jg.deals.push({ w: 'A', t: 1 })">添加一副</van-button>
      </template>
      <div v-else class="sc-inputs">
        <div><span>A 方小分</span><van-stepper v-model="jg.scoreA" min="0" max="999" /></div>
        <div><span>B 方小分</span><van-stepper v-model="jg.scoreB" min="0" max="999" /></div>
      </div>

      <div class="lbl">A 方判罚（判负/弃权/取消资格自动 6:2）</div>
      <div class="pen-grid"><span v-for="(txt, k) in PEN" :key="'pa' + k" :class="{ on: jg.penaltyA === Number(k) }" @click="jg.penaltyA = Number(k)">{{ txt }}</span></div>
      <div class="lbl">B 方判罚</div>
      <div class="pen-grid"><span v-for="(txt, k) in PEN" :key="'pb' + k" :class="{ on: jg.penaltyB === Number(k) }" @click="jg.penaltyB = Number(k)">{{ txt }}</span></div>

      <div class="adj-row">
        <label>A场分微调<input v-model.number="jg.adjPointA" type="number" step="0.5" /></label>
        <label>B场分微调<input v-model.number="jg.adjPointB" type="number" step="0.5" /></label>
        <label>A级差微调<input v-model.number="jg.adjNetA" type="number" step="1" /></label>
        <label>B级差微调<input v-model.number="jg.adjNetB" type="number" step="1" /></label>
      </div>
      <van-field v-model="jg.remark" placeholder="裁判改判/判罚说明（选填）" maxlength="120" style="background:var(--ios-fill);border-radius:10px;margin:10px 0" />
      <div style="display:flex;align-items:center;justify-content:space-between;margin-bottom:12px;font-size:13px">
        <span>确认后锁定本桌成绩</span>
        <van-switch v-model="jg.lock" size="20" active-color="#c81e1e" />
      </div>
      <van-button block round type="primary" color="#c81e1e" :loading="jg.saving" :disabled="jg.t?.locked === 1 && jg.lock" @click="submitJudge">确认并提交成绩</van-button>
    </van-popup>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import { get, post } from '@/api/request'
import NavBar from '@/components/NavBar.vue'

const LEVELS = ['2', '3', '4', '5', '6', '7', '8', '9', '10', 'J', 'Q', 'K', 'A', 'A+']
const PEN = { 0: '正常', 1: '判负', 2: '弃权', 3: '犯规', 4: '轮空', 5: '违例', 6: '取消资格', 7: '警告' }
const ST_TEXT = { 0: '待录分', 1: '待确认', 2: '已确认', 3: '有异议', 4: '轮空' }
const ST_TYPE = { 0: 'default', 1: 'warning', 2: 'success', 3: 'danger', 4: 'primary' }
const lvScore = lv => { const i = LEVELS.indexOf(String(lv || '').toUpperCase()); return i < 0 ? 2 : i + 2 }

const route = useRoute(), router = useRouter()
const initLoading = ref(true), list = ref([]), curId = ref(null), board = ref({}), round = ref(0)
const tab = ref('tables'), rkMode = ref('ind'), ckKw = ref('')

const filteredCheckin = computed(() => {
  const tiles = board.value.checkin?.tiles || []
  const k = ckKw.value.trim().toLowerCase()
  return k ? tiles.filter(x => `${x.fixedNo} ${x.name} ${x.unitName}`.toLowerCase().includes(k)) : tiles
})

async function loadEvents() {
  initLoading.value = true
  try {
    list.value = (await get('/app/referee/events')).data || []
    const q = Number(route.query.eventId)
    const hit = list.value.find(x => x.event.id === q) || list.value[0]
    if (hit) { curId.value = hit.event.id; round.value = 0; await loadBoard() }
  } finally { initLoading.value = false }
}
async function pickEvent(id) { curId.value = id; round.value = 0; await loadBoard() }
async function loadBoard() {
  if (!curId.value) return
  const r = await get(`/app/referee/events/${curId.value}/board`, { round: round.value || undefined })
  board.value = r.data || {}
  round.value = r.data?.round || 0
}
function openScreen(mode) { router.push(`/screen/${curId.value}${mode && mode !== 'board' ? '?mode=' + mode : ''}`) }

async function toggleCheckin(p) {
  const r = await post(`/app/referee/events/${curId.value}/checkin/${p.id}?checkedIn=${!p.checkedIn}`)
  showSuccessToast(r.msg); loadBoard()
}
async function checkinAll() {
  await showConfirmDialog({ title: '一键全员签到', message: '将本场所有有效报名一键标记为已签到？' })
  const r = await post(`/app/referee/events/${curId.value}/checkin-all`)
  showSuccessToast(r.msg); loadBoard()
}
async function arrangeNext() {
  await showConfirmDialog({ title: '编排下一轮', message: `确认立即编排第 ${(board.value.event?.currentRound || 0) + 1} 轮对阵？` })
  const r = await post(`/app/referee/events/${curId.value}/next`)
  showSuccessToast(r.msg); round.value = r.data || 0; tab.value = 'tables'; loadBoard()
}
async function copyLiveUrl() {
  const url = `${location.origin}${location.pathname}#/event/${curId.value}/live`
  try { await navigator.clipboard.writeText(url); showSuccessToast('已复制实时榜链接') } catch { showToast(url) }
}
async function checkConflicts() {
  if (!round.value) return showToast('尚未编排轮次')
  const r = await get(`/app/referee/events/${curId.value}/conflicts`, { round: round.value })
  const hits = r.data || []
  if (!hits.length) showSuccessToast(`第 ${round.value} 轮无同单位对战冲突`)
  else showConfirmDialog({ title: `发现 ${hits.length} 桌同单位对战`, message: hits.map(h => `${h.tableNo}号桌(${h.unit})：${h.namesA} vs ${h.namesB}`).join('\n'), showCancelButton: false })
}
async function unlockTable(t) {
  const r = await post(`/app/referee/tables/${t.id}/unlock`)
  showSuccessToast(r.msg); loadBoard()
}

const jg = reactive({
  show: false, t: null, mode: 'level', deals: [{ w: 'A', t: 1 }], levelA: '6', levelB: '2', scoreA: 0, scoreB: 0,
  penaltyA: 0, penaltyB: 0, adjPointA: 0, adjPointB: 0, adjNetA: 0, adjNetB: 0,
  lock: true, remark: '', saving: false
})
const previewScore = computed(() => {
  if ([1, 2, 6].includes(jg.penaltyA) && jg.penaltyB === 0) return [2, 6]
  if ([1, 2, 6].includes(jg.penaltyB) && jg.penaltyA === 0) return [6, 2]
  if (jg.mode === 'deals') {
    let a = 0, b = 0
    for (const d of jg.deals) { const w = 7 - d.t, l = d.t - 1; if (d.w === 'A') { a += w; b += l } else { b += w; a += l } }
    return [a, b]
  }
  return jg.mode === 'level' ? [lvScore(jg.levelA), lvScore(jg.levelB)] : [jg.scoreA || 0, jg.scoreB || 0]
})
function openJudge(t) {
  let ds = []
  try { ds = t.deals ? JSON.parse(t.deals) : [] } catch { ds = [] }
  Object.assign(jg, {
    show: true, t, mode: t.levelA || t.levelB ? 'level' : (ds.length ? 'deals' : (t.scoreA == null ? 'level' : 'total')),
    deals: ds.length ? ds.map(d => ({ w: d.w, t: Number(d.t) })) : [{ w: 'A', t: 1 }],
    levelA: t.levelA || '6', levelB: t.levelB || '2', scoreA: t.scoreA || 0, scoreB: t.scoreB || 0,
    penaltyA: t.penaltyA || 0, penaltyB: t.penaltyB || 0,
    adjPointA: Number(t.adjPointA || 0), adjPointB: Number(t.adjPointB || 0),
    adjNetA: t.adjNetA || 0, adjNetB: t.adjNetB || 0, lock: true, remark: ''
  })
}
async function unlockInPopup() {
  const r = await post(`/app/referee/tables/${jg.t.id}/unlock`)
  showSuccessToast(r.msg); jg.t = { ...jg.t, locked: 0 }; loadBoard()
}
async function submitJudge() {
  jg.saving = true
  try {
    const body = {
      penaltyA: jg.penaltyA, penaltyB: jg.penaltyB,
      adjPointA: jg.adjPointA || 0, adjPointB: jg.adjPointB || 0,
      adjNetA: jg.adjNetA || 0, adjNetB: jg.adjNetB || 0,
      lock: jg.lock, remark: jg.remark
    }
    const autoForfeit = ([1, 2, 6].includes(jg.penaltyA) && jg.penaltyB === 0) || ([1, 2, 6].includes(jg.penaltyB) && jg.penaltyA === 0)
    if (!autoForfeit) {
      if (jg.mode === 'level') { body.levelA = jg.levelA; body.levelB = jg.levelB }
      else if (jg.mode === 'deals') { body.deals = jg.deals }
      else { body.scoreA = jg.scoreA; body.scoreB = jg.scoreB }
    }
    const r = await post(`/app/referee/tables/${jg.t.id}/judge`, body)
    showSuccessToast(r.msg); jg.show = false; loadBoard()
  } finally { jg.saving = false }
}

onMounted(loadEvents)
</script>

<style scoped>
.ev-pills { display: flex; gap: 8px; padding: 10px 14px 4px; overflow-x: auto; scrollbar-width: none; }
.ev-pill {
  flex: 0 0 auto; max-width: 220px; padding: 7px 12px; border-radius: 12px;
  background: var(--ios-card); border: 1px solid var(--ios-sep); display: flex; flex-direction: column; gap: 2px;
}
.ev-pill span { font-size: 13px; font-weight: 700; }
.ev-pill small { font-size: 10.5px; color: var(--ios-text-3); }
.ev-pill.on { border-color: #c81e1e; background: rgba(200, 30, 30, .08); color: #991b1b; }
.hero-strip {
  margin: 8px 14px 6px; padding: 12px 14px; border-radius: 14px; color: #fef3c7;
  background: linear-gradient(135deg, #991b1b 0%, #c81e1e 60%, #7f1d1d 100%);
}
.hs-title { font-size: 15.5px; font-weight: 800; }
.hs-meta { display: flex; flex-wrap: wrap; gap: 6px 12px; font-size: 11.5px; opacity: .9; margin-top: 4px; }
.rd-bar { display: flex; align-items: center; gap: 8px; padding: 10px 14px 4px; overflow-x: auto; }
.rd-chip { padding: 4px 12px; border-radius: 99px; font-size: 12.5px; background: var(--ios-fill); color: var(--ios-text-2); flex-shrink: 0; }
.rd-chip.on { background: #c81e1e; color: #fff; font-weight: 600; }
.rd-ref { margin-left: auto; font-size: 18px; color: var(--ios-text-2); padding: 4px; }
.t-list { padding: 6px 0 24px; }
.t-card { padding: 11px 13px; border-left: 4px solid #94a3b8; }
.t-card.s1 { border-left-color: #f59e0b; } .t-card.s2 { border-left-color: #16a34a; } .t-card.s3 { border-left-color: #dc2626; }
.t-hd, .t-tags, .t-ft, .t-btns { display: flex; align-items: center; justify-content: space-between; gap: 6px; }
.t-hd { margin-bottom: 8px; }
.t-side { display: flex; align-items: center; gap: 8px; padding: 6px 9px; border-radius: 8px; background: var(--ios-fill); margin-bottom: 5px; }
.t-side.win { background: rgba(22, 163, 74, .12); }
.s-tag { width: 20px; height: 20px; border-radius: 5px; background: #fee2e2; color: #b91c1c; font-size: 11px; font-weight: 800; display: inline-flex; align-items: center; justify-content: center; flex-shrink: 0; }
.s-tag.b { background: #dbeafe; color: #1d4ed8; }
.s-nm { flex: 1; font-size: 13.5px; font-weight: 500; }
.s-lv { font-style: normal; font-size: 10.5px; color: #b91c1c; background: rgba(185, 28, 28, .1); padding: 1px 5px; border-radius: 4px; }
.s-sc { font-size: 18px; font-weight: 800; min-width: 24px; text-align: right; font-variant-numeric: tabular-nums; }
.t-side.win .s-sc { color: #16a34a; }
.t-ft { margin-top: 6px; }
.ck-kpi { display: grid; grid-template-columns: repeat(4, 1fr); padding: 12px 0; margin-top: 10px; text-align: center; }
.ck-kpi b { display: block; font-size: 18px; font-variant-numeric: tabular-nums; }
.ck-kpi span { font-size: 11px; color: var(--ios-text-2); }
.ck-kpi .ok b { color: #16a34a; } .ck-kpi .warn b { color: #d97706; }
.ck-bar { display: flex; align-items: center; gap: 8px; padding: 0 14px 8px; }
.ck-list { overflow: hidden; margin-bottom: 24px; }
.ck-row { display: flex; align-items: center; gap: 10px; padding: 10px 14px; border-bottom: .5px solid var(--ios-sep); }
.ck-no { font-size: 11.5px; font-weight: 700; color: #475569; background: var(--ios-fill); padding: 2px 7px; border-radius: 6px; flex-shrink: 0; }
.ck-info { flex: 1; min-width: 0; font-size: 13.5px; }
.rk-box { padding: 4px 10px 10px; margin-bottom: 24px; }
.rk-row { display: flex; align-items: center; padding: 8px 2px; border-bottom: .5px solid var(--ios-sep); font-size: 13px; font-variant-numeric: tabular-nums; }
.rk-row.th { font-size: 11px; color: var(--ios-text-3); }
.w1 { width: 32px; } .wf { flex: 1; min-width: 0; } .wn { width: 42px; text-align: right; } .wn.red { color: #c81e1e; }
.rk-b { font-style: normal; display: inline-flex; width: 20px; height: 20px; border-radius: 6px; align-items: center; justify-content: center; font-size: 11px; font-weight: 700; background: var(--ios-fill); }
.rk-b.b1 { background: #eab308; color: #fff; } .rk-b.b2 { background: #3b82f6; color: #fff; } .rk-b.b3 { background: #ef4444; color: #fff; }
.jg-hd { font-size: 16px; font-weight: 800; text-align: center; margin-bottom: 10px; }
.lock-tip { display: flex; align-items: center; justify-content: space-between; background: #fef3c7; color: #92400e; padding: 6px 10px; border-radius: 8px; font-size: 12px; margin-bottom: 8px; }
.jg-vs { display: flex; align-items: center; justify-content: space-between; gap: 8px; background: var(--ios-fill); padding: 8px 12px; border-radius: 10px; font-size: 13px; }
.jg-vs b { font-size: 20px; color: #c81e1e; flex-shrink: 0; }
.lbl { font-size: 12px; color: var(--ios-text-2); margin: 8px 0 5px; }
.lv-grid { display: grid; grid-template-columns: repeat(7, 1fr); gap: 6px; }
.lv-grid button { height: 32px; border-radius: 7px; border: 1px solid var(--ios-sep); background: var(--ios-card); font-weight: 700; font-size: 12.5px; color: var(--ios-text); }
.lv-grid button.on { background: #c81e1e; color: #fff; border-color: #c81e1e; }
.sc-inputs { display: flex; justify-content: space-around; padding: 10px 0; font-size: 13px; text-align: center; }
.sc-inputs span { display: block; margin-bottom: 6px; }
.pen-grid { display: flex; flex-wrap: wrap; gap: 6px; }
.pen-grid span { padding: 4px 10px; border-radius: 99px; font-size: 12px; background: var(--ios-fill); color: var(--ios-text-2); }
.pen-grid span.on { background: #dc2626; color: #fff; font-weight: 600; }
.adj-row { display: grid; grid-template-columns: repeat(2, 1fr); gap: 8px; margin-top: 10px; font-size: 12px; color: var(--ios-text-2); }
.adj-row label { display: flex; align-items: center; justify-content: space-between; gap: 6px; background: var(--ios-fill); padding: 5px 8px; border-radius: 8px; }
.adj-row input { width: 58px; border: none; background: var(--ios-card); border-radius: 5px; padding: 3px 6px; text-align: right; color: var(--ios-text); }
.empty-box { padding-top: 40px; }
.mini-tg { height: 28px; padding: 0 9px; border-radius: 6px; border: 1px solid var(--ios-sep); background: var(--ios-card); color: var(--ios-text-2); font-size: 12px; font-weight: 600; }
.mini-tg.on { background: #c81e1e; color: #fff; border-color: #c81e1e; }
</style>
