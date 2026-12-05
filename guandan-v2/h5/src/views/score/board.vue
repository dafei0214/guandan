<template>
  <div class="page no-tab">
    <NavBar><template #right><span class="nav-act" @click="remove">删除</span></template></NavBar>
    <template v-if="d">
      <div class="board">
        <div class="side" :class="{ on: side === 'A', play: g.status === 0 && lastWin === 'A' }" @click="side = 'A'">
          <div class="tn ellipsis">{{ g.teamA }}</div>
          <div class="lv">{{ L(g.levelA) }}</div>
          <div class="cap">{{ g.status === 1 && g.winner === 'A' ? '已过 A' : g.levelA === 14 ? '打 A 中' : '当前级' }}</div>
        </div>
        <div class="mid">
          <div class="cap">本局打</div>
          <div class="pl">{{ L(g.playLevel) }}</div>
          <div class="cap">第 {{ g.roundCount + 1 }} 局</div>
        </div>
        <div class="side" :class="{ on: side === 'B', play: g.status === 0 && lastWin === 'B' }" @click="side = 'B'">
          <div class="tn ellipsis">{{ g.teamB }}</div>
          <div class="lv">{{ L(g.levelB) }}</div>
          <div class="cap">{{ g.status === 1 && g.winner === 'B' ? '已过 A' : g.levelB === 14 ? '打 A 中' : '当前级' }}</div>
        </div>
      </div>
      <div v-if="g.status === 1" class="card card-pad done">
        <van-icon name="medal" color="#ff9500" size="28" />
        <div><b>{{ g.winner === 'A' ? g.teamA : g.teamB }} 过 A，本场结束</b><div class="footnote">共 {{ g.roundCount }} 局。记错了可以撤销最后一局。</div></div>
      </div>
      <template v-else>
        <div class="caption tip">① 点上方选择本局头游所在的一方，② 按末游位置选结果</div>
        <div class="res">
          <van-button v-for="r in RES" :key="r.v" round type="primary" :plain="!side" :disabled="!side" :loading="busy === r.v" @click="add(r.v)">
            <b>{{ r.t }}</b><small>{{ r.d }}</small>
          </van-button>
        </div>
      </template>
      <div class="ops">
        <van-button round plain size="small" icon="revoke" :disabled="!d.rounds.length" @click="undo">撤销最后一局</van-button>
      </div>
      <div class="section-title">每局记录</div>
      <div class="card">
        <div v-for="r in [...d.rounds].reverse()" :key="r.id" class="row">
          <span class="no">{{ r.roundNo }}</span>
          <div class="main">
            <div>打 {{ L(r.playLevel) }} · <b>{{ r.winSide === 'A' ? g.teamA : g.teamB }}</b> 头游 · {{ RES[r.result - 1].t }}</div>
            <div v-if="r.note" class="footnote">{{ r.note }}</div>
          </div>
          <div class="sc">{{ L(r.levelA) }} : {{ L(r.levelB) }}</div>
        </div>
        <van-empty v-if="!d.rounds.length" description="还没有记录，开打吧" />
      </div>
      <div class="card card-pad footnote rule">
        规则：双下（对家二游）升 3 级，对家三游升 2 级，对家末游升 1 级；下一局打上局赢家的级。打 A 时须本方头游且对家不是末游才算过 A；累计 {{ d.aFailLimit }} 次打 A 未过，退回打 2。
      </div>
    </template>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast } from 'vant'
import { del, get, post } from '@/api/request'
import NavBar from '@/components/NavBar.vue'
const route = useRoute(), router = useRouter()
const RES = [{ v: 1, t: '双下', d: '升 3 级' }, { v: 2, t: '对家三游', d: '升 2 级' }, { v: 3, t: '对家末游', d: '升 1 级' }]
const d = ref(null), side = ref(null), busy = ref(0)
const g = computed(() => d.value.game)
const lastWin = computed(() => d.value.rounds.at(-1)?.winSide)
const L = l => ({ 11: 'J', 12: 'Q', 13: 'K', 14: 'A' }[l] || l)
const id = route.params.id
async function load() { d.value = (await get('/app/score/' + id)).data }
async function add(result) {
  busy.value = result
  try { d.value = (await post(`/app/score/${id}/round`, { side: side.value, result })).data; side.value = null } finally { busy.value = 0 }
}
async function undo() { const r = await post(`/app/score/${id}/undo`); d.value = r.data; showSuccessToast(r.msg) }
async function remove() {
  await showConfirmDialog({ title: '删除记分', message: '删除后不可恢复，确定吗？' })
  await del('/app/score/' + id); showSuccessToast('已删除'); router.replace('/score')
}
onMounted(load)
</script>
<style scoped>
.nav-act { color: var(--ios-red); font-size: 15px; }
.board { display: grid; grid-template-columns: 1fr auto 1fr; gap: 10px; margin: 12px 16px; }
.side { background: var(--ios-card); border-radius: 16px; padding: 14px 10px; text-align: center; border: 2px solid transparent; position: relative; }
.side.on { border-color: var(--ios-red); background: rgba(255, 59, 48, .06); }
.side.play::after { content: '庄'; position: absolute; top: 8px; right: 8px; font-size: 11px; color: #fff; background: var(--ios-orange); border-radius: 6px; padding: 1px 5px; }
.tn { font-weight: 600; font-size: 15px; }
.lv { font-size: 48px; font-weight: 800; color: var(--ios-red); line-height: 1.15; font-variant-numeric: tabular-nums; }
.mid { display: flex; flex-direction: column; justify-content: center; align-items: center; padding: 0 4px; }
.pl { font-size: 30px; font-weight: 700; }
.cap { font-size: 12px; color: var(--ios-text-2); }
.tip { text-align: center; margin: 0 16px 8px; }
.res { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; margin: 0 16px; }
.res .van-button { height: 64px; } .res :deep(.van-button__text) { display: flex; flex-direction: column; line-height: 1.3; } .res small { font-size: 11px; opacity: .85; }
.done { display: flex; gap: 12px; align-items: center; }
.ops { text-align: center; margin: 12px 0 0; }
.row { display: flex; align-items: center; gap: 10px; padding: 10px 16px; position: relative; font-size: 14px; }
.row + .row::before { content: ''; position: absolute; top: 0; left: 46px; right: 0; border-top: .5px solid var(--ios-sep); }
.no { width: 22px; height: 22px; border-radius: 50%; background: var(--ios-fill); font-size: 12px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.main { flex: 1; min-width: 0; }
.sc { font-weight: 700; font-variant-numeric: tabular-nums; flex-shrink: 0; }
.rule { line-height: 1.6; }
</style>
