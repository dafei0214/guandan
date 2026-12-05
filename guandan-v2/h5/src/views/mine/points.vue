<template>
  <div class="page no-tab">
    <NavBar />
    <div v-if="m" class="hero" :style="{ '--c': RANK_COLORS[m.rankLevel] }">
      <van-icon name="medal" class="medal" />
      <div class="rk">{{ RANKS[m.rankLevel] }}</div>
      <div class="pts">{{ m.points }} <small>积分</small></div>
      <div class="bar"><i :style="{ width: progress + '%' }" /></div>
      <div class="footnote light">{{ m.rankLevel < 8 ? `距离「${RANKS[m.rankLevel + 1]}」还差约 ${Math.max(nextNeed - m.points, 0)} 积分，赛事与约局积分达标自动晋级` : '已达到最高段位' }}</div>
    </div>
    <div class="segment">
      <div :class="{ on: tab === 'p' }" @click="tab = 'p'">积分明细</div>
      <div :class="{ on: tab === 'r' }" @click="tab = 'r'">段位变更</div>
    </div>
    <van-pull-refresh v-if="tab === 'p'" v-model="state.refreshing" @refresh="onRefresh">
      <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="没有更多了" @load="onLoad">
        <div class="card">
          <div v-for="p in list" :key="p.id" class="row">
            <div class="main"><div class="ellipsis">{{ p.remark || dictLabel(dict, 'gd_point_source', p.sourceType) }}</div><div class="footnote">{{ dictLabel(dict, 'gd_point_source', p.sourceType) }} · {{ fmt(p.createTime) }}</div></div>
            <b :class="p.changePoints >= 0 ? 'up' : 'down'">{{ p.changePoints >= 0 ? '+' : '' }}{{ p.changePoints }}</b>
          </div>
        </div>
        <van-empty v-if="state.finished && !list.length" description="暂无积分记录，参加赛事即可获得积分" />
      </van-list>
    </van-pull-refresh>
    <div v-else class="card">
      <div v-for="r in ranks" :key="r.id" class="row">
        <div class="main"><div>{{ RANKS[r.beforeLevel] }} → <b :style="{ color: RANK_COLORS[r.afterLevel] }">{{ RANKS[r.afterLevel] }}</b></div><div class="footnote">{{ r.remark }} · {{ fmt(r.createTime) }}</div></div>
      </div>
      <van-empty v-if="!ranks.length" description="暂无段位变更" />
    </div>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { get } from '@/api/request'
import { useList } from '@/utils/useList'
import { fmt, RANKS, RANK_COLORS, useDict, dictLabel } from '@/utils'
import { useUserStore } from '@/store/user'
import NavBar from '@/components/NavBar.vue'
const user = useUserStore()
const m = computed(() => user.member)
const tab = ref('p'), ranks = ref([])
const dict = useDict('gd_point_source')
/* 段位积分门槛（与后台参数 gd.rank.thresholds 一致；赛事成绩、约局战绩使积分达标时自动晋级） */
const STEPS = ref([0, 0, 100, 300, 600, 1000, 1600, 2400, 3500])
const nextNeed = computed(() => STEPS.value[Math.min((m.value?.rankLevel || 1) + 1, 8)])
const progress = computed(() => {
  if (!m.value) return 0
  const lv = m.value.rankLevel; if (lv >= 8) return 100
  const a = STEPS.value[lv], b = STEPS.value[lv + 1]
  return Math.max(4, Math.min(100, ((m.value.points - a) / (b - a)) * 100))
})
const { list, state, onLoad, onRefresh } = useList('/app/mine/points')
onMounted(async () => {
  if (!user.member) user.load()
  get('/app/social/rules', null, { silent: true }).then(r => { STEPS.value = [0, ...r.data.rankSteps] }).catch(() => {})
  ranks.value = (await get('/app/mine/ranks')).data
})
</script>
<style scoped>
.hero { margin: 10px 16px 14px; border-radius: 18px; padding: 20px; color: #fff; text-align: center; background: linear-gradient(135deg, var(--c), #1c1c1e); position: relative; overflow: hidden; }
.medal { font-size: 44px; }
.rk { font-size: 26px; font-weight: 700; margin-top: 2px; } .pts { font-size: 18px; margin: 2px 0 12px; } .pts small { font-size: 13px; opacity: .8; }
.bar { height: 6px; border-radius: 3px; background: rgba(255,255,255,.25); overflow: hidden; } .bar i { display: block; height: 100%; background: #fff; border-radius: 3px; }
.light { color: rgba(255,255,255,.8); margin-top: 8px; }
.row { display: flex; align-items: center; padding: 12px 16px; gap: 10px; position: relative; }
.row + .row::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.main { flex: 1; min-width: 0; }
.up { color: var(--ios-green); font-size: 17px; } .down { color: var(--ios-red); font-size: 17px; }
</style>
