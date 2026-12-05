<template>
  <div class="arr">
    <div class="gd-card bar">
      <el-select v-model="eventId" filterable placeholder="选择赛事" style="width:320px" @change="onEvent">
        <el-option v-for="e in events" :key="e.id" :value="e.id" :label="e.name">
          <span>{{ e.name }}</span><span class="opt-st"><DictTag type="gd_event_status" :value="e.status" /></span>
        </el-option>
      </el-select>
      <template v-if="ev">
        <div class="chips">
          <span class="chip">{{ board.individual ? '个人赛 · 每桌4人' : '队伍赛 · 每桌2队' }}</span>
          <span class="chip">{{ FMT_MAP[ev.format] || '积分编排赛' }}</span>
          <span v-if="ev.scoringRuleVersion" class="chip">规则 {{ ev.scoringRuleVersion }}</span>
          <span class="chip">第 {{ ev.currentRound || 0 }} / {{ ev.totalRounds || '-' }} 轮</span>
          <span class="chip">有效报名 {{ board.entryCount }}</span>
          <DictTag type="gd_event_status" :value="ev.status" />
        </div>
        <div class="spacer" />
        <HelpTip :width="380" content="计分规则（6 分制）：每副双上 6:0、头游+三游 5:1、头游+末游 4:2；本桌小分合计多者胜，场分 胜2/平1/负0，轮空记场分1。排名依次比较 场分 → 小分 → 净胜小分 → 胜轮数。编排：首轮随机派位，积分编排赛之后按排名相邻配对并避免重复相遇。选手扫描桌牌二维码录分，对方选手确认后生效；有异议由裁判在此改判。" />
        <el-button v-if="hasPerm('gd:eventArrange:arrange')" icon="Setting" :disabled="ev.status >= 2" @click="openSetting">赛制设置</el-button>
        <el-button v-if="hasPerm('gd:eventArrange:arrange')" icon="Switch" :disabled="(board.tables?.length || 0) < 2 || ev.status >= 2" @click="openSwap">手动调桌</el-button>
        <el-button icon="Postcard" :disabled="!board.tables?.length" @click="qrVisible = true">桌牌二维码</el-button>
        <el-button icon="Monitor" @click="openScreen">横屏大屏</el-button>
        <el-button icon="DataLine" @click="openLive">实时榜</el-button>
        <el-button v-if="hasPerm('gd:award:add') && ev.status === 2" type="warning" icon="Medal" @click="autoAward">一键颁奖发证</el-button>
        <el-button v-if="hasPerm('gd:eventArrange:arrange')" plain type="warning" icon="RefreshLeft" :disabled="!ev.currentRound || ev.status >= 2" @click="undo">撤销本轮</el-button>
        <el-button v-if="hasPerm('gd:eventArrange:arrange')" type="primary" icon="Operation" :disabled="ev.status >= 2" @click="next">编排第 {{ (ev.currentRound || 0) + 1 }} 轮</el-button>
        <el-button v-if="hasPerm('gd:eventArrange:finish')" type="success" icon="Trophy" :disabled="!ev.currentRound || ev.status >= 2" @click="finish">结束并发放积分</el-button>
      </template>
    </div>

    <div v-if="ev" class="main">
      <div class="gd-card panel grow2">
        <div class="ph">
          <span>对阵与成绩
            <el-radio-group v-if="ev.currentRound" v-model="round" size="small" style="margin-left:10px" @change="load">
              <el-radio-button v-for="r in ev.currentRound" :key="r" :value="r">第 {{ r }} 轮</el-radio-button>
            </el-radio-group>
          </span>
          <span class="sub">待确认 {{ board.pending || 0 }} 桌 · <el-switch v-model="auto" size="small" /> 自动刷新</span>
        </div>
        <div v-if="board.tables?.length" class="tables">
          <div v-for="t in board.tables" :key="t.id" class="tb" :class="'s' + t.status">
            <div class="tb-h"><b>{{ t.tableNo }} 号桌</b><DictTag type="gd_table_status" :value="t.status" /></div>
            <div class="vs">
              <div class="side" :class="{ win: t.status === 2 && t.scoreA > t.scoreB }"><span class="nm" :title="t.namesA">{{ t.namesA }}</span><span class="sc">{{ t.scoreA ?? '-' }}</span></div>
              <div class="side" :class="{ win: t.status === 2 && t.scoreB > t.scoreA }"><span class="nm" :title="t.namesB">{{ t.namesB }}</span><span class="sc">{{ t.status === 4 ? '' : (t.scoreB ?? '-') }}</span></div>
            </div>
            <div class="tb-f">
              <span class="meta" :title="t.remark">{{ meta(t) }}</span>
              <el-button v-if="t.status !== 4 && hasPerm('gd:eventArrange:score') && ev.status < 2" link type="primary" @click="openJudge(t)">{{ t.status === 2 ? '改判' : '录分' }}</el-button>
            </div>
          </div>
        </div>
        <el-empty v-else :image-size="80" :description="ev.currentRound ? '本轮无对阵' : '尚未编排，点击右上角“编排第 1 轮”开始比赛'" />
      </div>
      <div class="gd-card panel">
        <div class="ph"><span>实时榜单</span><span class="sub">场分 → 小分 → 净胜</span></div>
        <el-table :data="board.standings" size="small" height="100%">
          <el-table-column label="名次" width="56" align="center"><template #default="{ row }"><span class="no" :class="'n' + row.rank">{{ row.rank }}</span></template></el-table-column>
          <el-table-column prop="name" :label="board.individual ? '选手' : '队伍'" min-width="100" show-overflow-tooltip />
          <el-table-column prop="point" label="场分" width="56" align="center" />
          <el-table-column prop="score" label="小分" width="56" align="center" />
          <el-table-column prop="net" label="净胜" width="56" align="center" />
          <el-table-column label="胜/轮" width="62" align="center"><template #default="{ row }">{{ row.wins }}/{{ row.played }}</template></el-table-column>
        </el-table>
      </div>
    </div>
    <div v-else class="gd-card empty"><el-empty description="请选择要编排的赛事" /></div>

    <!-- 裁判录分 -->
    <el-dialog v-model="judge.visible" :title="`裁判录分 · ${judge.t?.tableNo} 号桌`" width="640px" :close-on-click-modal="false" draggable>
      <div class="jvs"><span>A：{{ judge.t?.namesA }}</span><b>{{ calc[0] }} : {{ calc[1] }}</b><span>B：{{ judge.t?.namesB }}</span></div>
      <el-radio-group v-model="judge.mode" size="small" style="margin:8px 0">
        <el-radio-button value="deals">逐副录入</el-radio-button><el-radio-button value="total">直接录入小分</el-radio-button>
      </el-radio-group>
      <template v-if="judge.mode === 'deals'">
        <div v-for="(d, i) in judge.deals" :key="i" class="deal">
          <span class="di">第 {{ i + 1 }} 副</span>
          <el-radio-group v-model="d.w" size="small"><el-radio-button value="A">A 方胜</el-radio-button><el-radio-button value="B">B 方胜</el-radio-button></el-radio-group>
          <el-select v-model="d.t" size="small" style="width:170px"><el-option v-for="o in TYPES" :key="o.v" :value="o.v" :label="o.l" /></el-select>
          <el-button link type="danger" icon="Delete" @click="judge.deals.splice(i, 1)" />
        </div>
        <el-button size="small" icon="Plus" @click="judge.deals.push({ w: 'A', t: 1 })">添加一副</el-button>
      </template>
      <el-form v-else inline>
        <el-form-item label="A 方小分"><el-input-number v-model="judge.scoreA" :min="0" :max="999" /></el-form-item>
        <el-form-item label="B 方小分"><el-input-number v-model="judge.scoreB" :min="0" :max="999" /></el-form-item>
      </el-form>
      <el-input v-model="judge.remark" placeholder="改判说明（选填）" maxlength="100" style="margin-top:10px" />
      <template #footer>
        <el-button @click="judge.visible = false">取消</el-button>
        <el-button type="primary" :loading="judge.saving" @click="saveJudge">确认成绩</el-button>
      </template>
    </el-dialog>

    <!-- 赛制设置 -->
    <el-dialog v-model="setting.visible" title="赛制设置" width="460px" :close-on-click-modal="false" draggable>
      <el-form label-width="90px">
        <el-form-item label="参赛形式">
          <el-radio-group v-model="setting.playMode" :disabled="!!ev?.currentRound"><el-radio :value="1">个人赛（每桌4人）</el-radio><el-radio :value="2">队伍赛（每桌2队）</el-radio></el-radio-group>
        </el-form-item>
        <el-form-item label="赛制">
          <el-select v-model="setting.format" style="width:100%">
            <el-option :value="1" label="积分编排赛（瑞士制）" />
            <el-option :value="2" label="随机团团转" />
            <el-option :value="3" label="单循环（贝格尔表 · 队伍赛）" />
            <el-option :value="4" label="双循环（贝格尔表 · 队伍赛）" />
            <el-option :value="5" label="单败淘汰赛（蛇形种子+轮空）" />
          </el-select>
        </el-form-item>
        <el-form-item label="总轮数"><el-input-number v-model="setting.totalRounds" :min="1" :max="20" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="setting.visible = false">取消</el-button>
        <el-button type="primary" @click="saveSetting">保存</el-button>
      </template>
    </el-dialog>

    <!-- 手动调桌 -->
    <el-dialog v-model="swap.visible" title="手动调桌（同轮次）" width="520px" :close-on-click-modal="false">
      <el-form label-width="92px">
        <el-form-item label="调桌方式">
          <el-radio-group v-model="swap.mode">
            <el-radio value="tableNo">互换两桌桌号</el-radio>
            <el-radio value="sideB">交换两桌 B 方对手</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="第一张桌">
          <el-select v-model="swap.tableIdA" style="width:100%">
            <el-option v-for="t in board.tables || []" :key="t.id" :value="t.id" :label="`${t.tableNo}号桌：${t.namesA} vs ${t.namesB}`" />
          </el-select>
        </el-form-item>
        <el-form-item label="第二张桌">
          <el-select v-model="swap.tableIdB" style="width:100%">
            <el-option v-for="t in board.tables || []" :key="t.id" :value="t.id" :label="`${t.tableNo}号桌：${t.namesA} vs ${t.namesB}`" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="swap.visible = false">取消</el-button>
        <el-button type="primary" @click="doSwap">确认调桌</el-button>
      </template>
    </el-dialog>

    <!-- 桌牌二维码 -->
    <el-dialog v-model="qrVisible" :title="`第 ${round} 轮桌牌二维码（HMAC签名防串桌 · A4打印）`" width="860px" :close-on-click-modal="false" draggable>
      <div class="qrs" id="qr-print">
        <div v-for="t in board.tables?.filter(x => x.status !== 4)" :key="t.id" class="qr">
          <img :src="qrMap[t.id]" alt="" />
          <b>{{ t.tableNo }} 号桌</b>
          <span>{{ ev?.name }} · 第 {{ round }} 轮</span>
        </div>
      </div>
      <template #footer>
        <span class="sub" style="float:left;line-height:32px">打印后放在对应牌桌，赛后本桌选手用微信扫码录分</span>
        <el-button @click="qrVisible = false">关闭</el-button>
        <el-button type="primary" icon="Printer" @click="printQr">打印</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import QRCode from 'qrcode'
import { get, post, put } from '@/api/request'
import { hasPerm } from '@/utils/perm'
import DictTag from '@/components/DictTag.vue'
import HelpTip from '@/components/HelpTip.vue'

const TYPES = [{ v: 1, l: '双上（6:0）' }, { v: 2, l: '头游+三游（5:1）' }, { v: 3, l: '头游+末游（4:2）' }]
const FMT_MAP = { 1: '积分编排赛', 2: '随机团团转', 3: '单循环(贝格尔)', 4: '双循环(贝格尔)', 5: '单败淘汰赛' }
const H5 = import.meta.env.VITE_H5_BASE || (location.port === '5173' ? location.origin.replace(':5173', ':5174') + '/h5/' : location.origin + '/h5/')
const route = useRoute()
const events = ref([]), eventId = ref(null), board = ref({}), round = ref(0), auto = ref(true), qrVisible = ref(false), qrMap = ref({})
const ev = computed(() => board.value.event)
let timer = null

async function loadEvents() {
  events.value = (await get('/admin/gd/eventArrange/events')).data
  const q = Number(route.query.eventId)
  eventId.value = q || events.value.find(e => e.status === 1)?.id || events.value[0]?.id || null
  if (eventId.value) { round.value = 0; await load() }
}
async function load() {
  if (!eventId.value) return
  const r = await get(`/admin/gd/eventArrange/${eventId.value}/board`, { round: round.value || undefined })
  board.value = r.data
  round.value = r.data.round
}
function onEvent() { round.value = 0; load() }
function meta(t) {
  if (t.status === 4) return t.remark || '轮空'
  if (t.status === 3) return t.remark
  if (t.status === 2) return t.confirmName ? `${t.submitName} 录分 · ${t.confirmName} 确认` : (t.remark || '已确认')
  if (t.status === 1) return `${t.submitName || ''} 已录分，待对方确认`
  return '等待选手扫码录分'
}
async function next() {
  await ElMessageBox.confirm(`确认编排第 ${(ev.value.currentRound || 0) + 1} 轮？编排后将通知选手就位。`, '编排对阵', { type: 'info', closeOnClickModal: false })
  const r = await post(`/admin/gd/eventArrange/${eventId.value}/next`)
  ElMessage.success(r.msg); round.value = r.data; load()
}
async function undo() {
  await ElMessageBox.confirm(`撤销第 ${ev.value.currentRound} 轮编排？仅在本轮尚未录入成绩时可撤销。`, '撤销本轮', { type: 'warning', closeOnClickModal: false })
  const r = await post(`/admin/gd/eventArrange/${eventId.value}/undo`)
  ElMessage.success(r.msg); round.value = 0; load()
}
async function finish() {
  await ElMessageBox.confirm('结束赛事后将按当前榜单写入名次与积分（冠军 100%、亚军 70%、季军 50%、其余 20% 的冠军积分），并通知全部选手，不可撤销。', '结束并发放积分', { type: 'warning', confirmButtonText: '确认结束', closeOnClickModal: false })
  const r = await post(`/admin/gd/eventArrange/${eventId.value}/finish`)
  ElMessage.success(r.msg); load(); loadEvents()
}
function openLive() { window.open(`${H5}#/event/${eventId.value}/live`, '_blank') }
function openScreen() { window.open(`${H5}#/screen/${eventId.value}`, '_blank') }
async function autoAward() {
  const r = await post(`/admin/gd/award/auto/${eventId.value}`)
  ElMessage.success(r.msg || '发奖完成')
}
const swap = reactive({ visible: false, mode: 'tableNo', tableIdA: null, tableIdB: null })
function openSwap() {
  const ts = board.value.tables || []
  Object.assign(swap, { visible: true, mode: 'tableNo', tableIdA: ts[0]?.id || null, tableIdB: ts[1]?.id || null })
}
async function doSwap() {
  const r = await put('/admin/gd/eventArrange/swap', { tableIdA: swap.tableIdA, tableIdB: swap.tableIdB, mode: swap.mode })
  ElMessage.success(r.msg); swap.visible = false; load()
}

const judge = reactive({ visible: false, t: null, mode: 'deals', deals: [], scoreA: 0, scoreB: 0, remark: '', saving: false })
const calc = computed(() => {
  if (judge.mode === 'total') return [judge.scoreA || 0, judge.scoreB || 0]
  let a = 0, b = 0
  for (const d of judge.deals) { const w = 7 - d.t, l = d.t - 1; if (d.w === 'A') { a += w; b += l } else { b += w; a += l } }
  return [a, b]
})
function openJudge(t) {
  let deals = []
  try { deals = t.deals ? JSON.parse(t.deals) : [] } catch { deals = [] }
  Object.assign(judge, { visible: true, t, mode: deals.length || t.scoreA == null ? 'deals' : 'total', deals: deals.length ? deals.map(d => ({ w: d.w, t: Number(d.t) })) : [{ w: 'A', t: 1 }], scoreA: t.scoreA || 0, scoreB: t.scoreB || 0, remark: '' })
}
async function saveJudge() {
  judge.saving = true
  try {
    const body = judge.mode === 'deals' ? { deals: judge.deals, remark: judge.remark } : { scoreA: judge.scoreA, scoreB: judge.scoreB, remark: judge.remark }
    const r = await put(`/admin/gd/eventArrange/table/${judge.t.id}`, body)
    ElMessage.success(r.msg); judge.visible = false; load()
  } finally { judge.saving = false }
}

const setting = reactive({ visible: false, playMode: 1, format: 1, totalRounds: 3 })
function openSetting() {
  Object.assign(setting, { visible: true, playMode: ev.value.playMode || (ev.value.eventType === 1 ? 1 : 2), format: ev.value.format || 1, totalRounds: ev.value.totalRounds || 3 })
}
async function saveSetting() {
  const r = await put(`/admin/gd/eventArrange/${eventId.value}/setting`, { playMode: setting.playMode, format: setting.format, totalRounds: setting.totalRounds })
  ElMessage.success(r.msg); setting.visible = false; load()
}

watch(qrVisible, async v => {
  if (!v) return
  const m = {}
  for (const t of board.value.tables || []) {
    const sig = board.value.tableSigs?.[t.id] || ''
    m[t.id] = await QRCode.toDataURL(`${H5}#/event/table/${t.id}${sig ? '?sig=' + sig : ''}`, { width: 220, margin: 1 })
  }
  qrMap.value = m
})
function printQr() {
  const w = window.open('', '_blank')
  w.document.write(`<html><head><title>桌牌二维码</title><style>body{font-family:sans-serif}.qrs{display:flex;flex-wrap:wrap;gap:24px}.qr{width:240px;text-align:center;border:1px dashed #999;padding:12px;display:flex;flex-direction:column;gap:4px}b{font-size:22px}</style></head><body>${document.getElementById('qr-print').outerHTML}</body></html>`)
  w.document.close(); w.focus(); setTimeout(() => w.print(), 300)
}

onMounted(() => {
  loadEvents()
  timer = setInterval(() => { if (auto.value && !judge.visible && !qrVisible.value && ev.value?.status === 1) load() }, 15000)
})
onBeforeUnmount(() => clearInterval(timer))
</script>

<style scoped>
.arr { height: 100%; display: flex; flex-direction: column; gap: 12px; min-height: 0; }
.bar { display: flex; align-items: center; gap: 10px; padding: 12px 16px; flex-wrap: wrap; flex-shrink: 0; }
.bar .spacer { flex: 1; }
.chips { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; }
.chip { background: var(--el-fill-color-light); border-radius: 6px; padding: 3px 8px; font-size: 12px; color: var(--gd-text-2); }
.opt-st { float: right; }
.main { flex: 1; min-height: 0; display: flex; gap: 12px; }
.panel { flex: 1; min-width: 0; padding: 12px 14px; display: flex; flex-direction: column; min-height: 0; }
.panel.grow2 { flex: 2.2; }
.ph { font-weight: 600; margin-bottom: 10px; display: flex; justify-content: space-between; align-items: center; }
.sub { font-weight: 400; font-size: 12px; color: var(--gd-text-2); display: inline-flex; align-items: center; gap: 4px; }
.tables { flex: 1; min-height: 0; overflow: auto; display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 12px; align-content: start; }
.tb { border: 1px solid var(--gd-border); border-radius: 10px; padding: 10px 12px; display: flex; flex-direction: column; gap: 8px; border-left: 4px solid #8e8e93; }
.tb.s1 { border-left-color: #ff9500; } .tb.s2 { border-left-color: #34c759; } .tb.s3 { border-left-color: #ff3b30; } .tb.s4 { opacity: .75; }
.tb-h { display: flex; justify-content: space-between; align-items: center; }
.vs { display: flex; flex-direction: column; gap: 6px; }
.side { display: flex; justify-content: space-between; align-items: center; background: var(--el-fill-color-light); border-radius: 8px; padding: 6px 10px; }
.side .nm { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.side .sc { font-size: 20px; font-weight: 700; min-width: 28px; text-align: right; }
.side.win { background: rgba(52, 199, 89, .12); }
.side.win .sc { color: #34c759; }
.tb-f { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
.meta { font-size: 12px; color: var(--gd-text-2); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.no { display: inline-flex; width: 22px; height: 22px; border-radius: 6px; align-items: center; justify-content: center; font-weight: 700; font-size: 12px; background: var(--el-fill-color); }
.n1 { background: #e8453c; color: #fff; } .n2 { background: #ff9500; color: #fff; } .n3 { background: #ffcc00; color: #fff; }
.empty { flex: 1; display: flex; align-items: center; justify-content: center; }
.jvs { display: flex; justify-content: space-between; align-items: center; background: var(--el-fill-color-light); border-radius: 8px; padding: 10px 14px; }
.jvs b { font-size: 22px; }
.deal { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; }
.di { width: 52px; color: var(--gd-text-2); font-size: 13px; }
.qrs { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }
.qr { border: 1px dashed var(--gd-border); border-radius: 10px; padding: 12px; display: flex; flex-direction: column; align-items: center; gap: 4px; }
.qr img { width: 180px; height: 180px; }
.qr span { font-size: 12px; color: var(--gd-text-2); }
</style>
