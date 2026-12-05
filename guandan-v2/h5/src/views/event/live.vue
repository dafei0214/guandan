<template>
  <div class="page no-tab">
    <NavBar><template #right><span style="font-size:13px;font-weight:600;color:var(--ios-red)" @click="$router.push('/screen/' + $route.params.id)">投屏大屏</span></template></NavBar>
    <template v-if="d">
      <div class="head">
        <div class="chips"><span class="chip" :class="EVENT_STATUS[e.status][1]">{{ EVENT_STATUS[e.status][0] }}</span><span class="chip blue">{{ d.individual ? '个人赛' : '队伍赛' }}</span><span class="chip">{{ { 1: '积分编排赛', 2: '随机团团转', 3: '单循环(贝格尔表)', 4: '双循环(贝格尔表)', 5: '单败淘汰赛' }[e.format] || '积分编排赛' }}</span><span v-if="e.scoringRuleVersion" class="chip orange">{{ e.scoringRuleVersion }}</span></div>
        <h2>{{ e.name }}</h2>
        <div class="caption">{{ e.baseName }} · 第 {{ e.currentRound || 0 }} / {{ e.totalRounds || '-' }} 轮 · 每 10 秒自动刷新</div>
      </div>
      <div v-if="d.myTable" class="card card-pad mine" @click="$router.push('/event/table/' + d.myTable.id)">
        <div class="mt"><span>我的对阵 · 第 {{ d.round }} 轮 {{ d.myTable.tableNo }} 号桌</span><span class="chip" :class="TS[d.myTable.status][1]">{{ TS[d.myTable.status][0] }}</span></div>
        <div class="mvs">
          <div :class="{ me: d.myTable.mySide === 'A' }">{{ d.myTable.namesA }}</div>
          <b>{{ d.myTable.scoreA ?? '-' }} : {{ d.myTable.status === 4 ? '' : (d.myTable.scoreB ?? '-') }}</b>
          <div :class="{ me: d.myTable.mySide === 'B' }">{{ d.myTable.namesB }}</div>
        </div>
        <van-button v-if="action" round block type="primary" size="small" style="margin-top:10px">{{ action }}</van-button>
      </div>
      <div class="segment" style="margin-top:4px">
        <div :class="{ on: tab === 's' }" @click="tab = 's'">实时榜单</div>
        <div :class="{ on: tab === 't' }" @click="tab = 't'">本轮对阵</div>
      </div>
      <template v-if="tab === 's'">
        <div class="card">
          <div class="srow th"><span class="rk">名次</span><span class="nm">{{ d.individual ? '选手' : '队伍' }}</span><span class="n">场分</span><span class="n">小分</span><span class="n">净胜</span></div>
          <div v-for="s in d.standings" :key="s.signupId" class="srow" :class="{ me: user.member && s.memberId === user.member.id }">
            <span class="rk"><i :class="'r' + s.rank">{{ s.rank }}</i></span><span class="nm ellipsis">{{ s.name }}</span>
            <b class="n">{{ s.point }}</b><span class="n">{{ s.score }}</span><span class="n" :class="s.net > 0 ? 'up' : s.net < 0 ? 'dn' : ''">{{ s.net > 0 ? '+' : '' }}{{ s.net }}</span>
          </div>
          <van-empty v-if="!d.standings.length" description="暂无选手" />
        </div>
        <p class="footnote tip">排名依次比较场分（胜2平1负0，轮空1）→ 小分（每副双上6:0、头游+三游5:1、头游+末游4:2）→ 净胜小分。</p>
      </template>
      <template v-else>
        <div v-if="e.currentRound > 1" class="rounds">
          <span v-for="r in e.currentRound" :key="r" class="chip" :class="{ red: r === round }" @click="round = r; load()">第 {{ r }} 轮</span>
        </div>
        <div v-for="t in d.tables" :key="t.id" class="card card-pad tb" @click="t.status !== 4 && $router.push('/event/table/' + t.id)">
          <div class="mt"><span>{{ t.tableNo }} 号桌</span><span class="chip" :class="TS[t.status][1]">{{ TS[t.status][0] }}</span></div>
          <div class="side" :class="{ win: t.status === 2 && t.scoreA > t.scoreB }"><span class="ellipsis">{{ t.namesA }}</span><b>{{ t.scoreA ?? '-' }}</b></div>
          <div class="side" :class="{ win: t.status === 2 && t.scoreB > t.scoreA }"><span class="ellipsis">{{ t.namesB }}</span><b>{{ t.status === 4 ? '' : (t.scoreB ?? '-') }}</b></div>
        </div>
        <van-empty v-if="!d.tables.length" description="尚未编排对阵，请等待裁判开赛" />
      </template>
    </template>
  </div>
</template>
<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { get } from '@/api/request'
import { EVENT_STATUS } from '@/utils'
import { useUserStore } from '@/store/user'
import NavBar from '@/components/NavBar.vue'
const TS = { 0: ['待录分', 'gray'], 1: ['待确认', 'orange'], 2: ['已确认', 'green'], 3: ['有异议', 'red'], 4: ['轮空', 'gray'] }
const route = useRoute(), user = useUserStore()
const d = ref(null), tab = ref('s'), round = ref(0)
const e = computed(() => d.value?.event)
const action = computed(() => {
  const t = d.value?.myTable
  if (!t || e.value.status !== 1 || t.roundNo !== e.value.currentRound) return ''
  if (t.status === 0 || t.status === 3) return '扫码录分 / 录入本桌成绩'
  if (t.status === 1) return t.submitSide === t.mySide ? '已提交，等待对方确认' : '对方已录分，去确认'
  return ''
})
let timer
async function load() {
  const r = await get(`/app/events/${route.params.id}/live`, { round: round.value || undefined }, { silent: true })
  d.value = r.data; round.value = r.data.round
}
onMounted(() => { load(); if (!user.member) user.load(); timer = setInterval(() => { if (e.value?.status === 1) load() }, 10000) })
onUnmounted(() => clearInterval(timer))
</script>
<style scoped>
.head { padding: 12px 20px 10px; } .head h2 { margin: 8px 0 4px; font-size: 24px; }
.chips { display: flex; gap: 6px; flex-wrap: wrap; }
.mine { border: 1.5px solid var(--ios-red); }
.mt { display: flex; justify-content: space-between; align-items: center; font-weight: 600; margin-bottom: 8px; }
.mvs { display: flex; align-items: center; gap: 10px; text-align: center; }
.mvs > div { flex: 1; font-size: 14px; color: var(--ios-text-2); } .mvs .me { color: var(--ios-red); font-weight: 600; }
.mvs b { font-size: 26px; font-variant-numeric: tabular-nums; }
.srow { display: flex; align-items: center; padding: 11px 16px; gap: 8px; position: relative; font-variant-numeric: tabular-nums; }
.srow + .srow::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.srow.th { font-size: 12px; color: var(--ios-text-3); padding: 8px 16px; }
.srow.me { background: rgba(255, 59, 48, .06); }
.rk { width: 40px; } .rk i { font-style: normal; display: inline-flex; width: 24px; height: 24px; border-radius: 7px; align-items: center; justify-content: center; background: var(--ios-fill); font-size: 13px; font-weight: 600; }
.rk .r1 { background: #ff3b30; color: #fff; } .rk .r2 { background: #ff9500; color: #fff; } .rk .r3 { background: #ffcc00; color: #fff; }
.nm { flex: 1; min-width: 0; } .n { width: 42px; text-align: right; } .up { color: var(--ios-green); } .dn { color: var(--ios-red); }
.tip { margin: 0 24px; }
.rounds { display: flex; gap: 8px; padding: 0 16px 10px; overflow-x: auto; }
.tb .side { display: flex; justify-content: space-between; align-items: center; padding: 6px 10px; border-radius: 8px; background: var(--ios-fill); margin-top: 6px; gap: 8px; }
.tb .side b { font-size: 18px; } .tb .side.win { background: rgba(52, 199, 89, .14); } .tb .side.win b { color: var(--ios-green); }
</style>
