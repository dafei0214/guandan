<template>
  <div>
    <div class="segment">
      <div :class="{ on: type === 'points' }" @click="sw('points')">积分榜</div>
      <div :class="{ on: type === 'rank' }" @click="sw('rank')">段位榜</div>
    </div>
    <van-pull-refresh v-model="refreshing" @refresh="load">
      <div v-if="list.length" class="podium">
        <div v-for="i in [1, 0, 2]" :key="i" class="pd" :class="'p' + (i + 1)">
          <template v-if="list[i]">
            <div class="av" :style="{ background: RANK_COLORS[list[i].rankLevel] }">{{ list[i].nickname.slice(0, 1) }}<span class="no">{{ i + 1 }}</span></div>
            <div class="nm ellipsis">{{ list[i].nickname }}</div>
            <div class="footnote">{{ type === 'rank' ? RANKS[list[i].rankLevel] : list[i].points + ' 分' }}</div>
            <div class="stand" />
          </template>
        </div>
      </div>
      <div class="card">
        <div v-for="(m, i) in list.slice(3)" :key="m.id" class="row" :class="{ me: me && me.id === m.id }">
          <span class="idx">{{ i + 4 }}</span>
          <div class="av sm" :style="{ background: RANK_COLORS[m.rankLevel] }">{{ m.nickname.slice(0, 1) }}</div>
          <div class="main"><div class="ellipsis">{{ m.nickname }}</div><div class="footnote">{{ m.city || '—' }} · 参赛 {{ m.matchCount || 0 }} 次</div></div>
          <span class="chip" :style="{ color: RANK_COLORS[m.rankLevel] }">{{ RANKS[m.rankLevel] }}</span>
          <b class="pts">{{ m.points }}</b>
        </div>
        <van-empty v-if="loaded && !list.length" description="暂无排行数据" />
      </div>
      <div style="height:64px" />
    </van-pull-refresh>
    <div v-if="me" class="mybar" :style="{ bottom: bottom }">
      <span class="idx">{{ myRank || '-' }}</span>
      <div class="av sm" :style="{ background: RANK_COLORS[me.rankLevel] }">{{ me.nickname.slice(0, 1) }}</div>
      <div class="main"><div>我</div><div class="footnote">{{ myRank ? '当前第 ' + myRank + ' 名' : '暂未进入前 100 名' }}</div></div>
      <span class="chip" :style="{ color: RANK_COLORS[me.rankLevel] }">{{ RANKS[me.rankLevel] }}</span>
      <b class="pts">{{ me.points }}</b>
    </div>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { get } from '@/api/request'
import { RANKS, RANK_COLORS } from '@/utils'
defineProps({ bottom: { type: String, default: 'calc(0px + env(safe-area-inset-bottom))' } })
const type = ref('points'), list = ref([]), me = ref(null), myRank = ref(0), refreshing = ref(false), loaded = ref(false)
async function load() {
  const r = await get('/app/ranking', { type: type.value })
  list.value = r.data.list; me.value = r.data.me || null; myRank.value = r.data.myRank || 0
  refreshing.value = false; loaded.value = true
}
const sw = t => { type.value = t; load() }
onMounted(load)
</script>
<style scoped>
.podium { display: flex; align-items: flex-end; justify-content: center; gap: 8px; padding: 10px 16px 0; }
.pd { flex: 1; text-align: center; min-width: 0; }
.av { position: relative; width: 56px; height: 56px; border-radius: 50%; margin: 0 auto 6px; color: #fff; font-weight: 600; font-size: 22px; display: flex; align-items: center; justify-content: center; border: 3px solid var(--ios-card); }
.p1 .av { width: 68px; height: 68px; font-size: 26px; border-color: #ffd60a; }
.p2 .av { border-color: #c7c7cc; } .p3 .av { border-color: #d0a067; }
.no { position: absolute; bottom: -6px; right: -4px; width: 22px; height: 22px; border-radius: 50%; font-size: 12px; background: var(--ios-red); display: flex; align-items: center; justify-content: center; border: 2px solid var(--ios-card); }
.nm { font-weight: 600; font-size: 14px; }
.stand { margin-top: 8px; border-radius: 12px 12px 0 0; background: var(--ios-card); height: 46px; }
.p1 .stand { height: 66px; background: linear-gradient(180deg, rgba(255,214,10,.35), var(--ios-card)); }
.p2 .stand { background: linear-gradient(180deg, rgba(199,199,204,.4), var(--ios-card)); }
.p3 .stand { height: 34px; background: linear-gradient(180deg, rgba(208,160,103,.35), var(--ios-card)); }
.podium + .card { border-top-left-radius: 0; border-top-right-radius: 0; }
.row, .mybar { display: flex; align-items: center; gap: 10px; padding: 10px 16px; position: relative; }
.row + .row::before { content: ''; position: absolute; top: 0; left: 50px; right: 0; border-top: .5px solid var(--ios-sep); }
.row.me { background: rgba(255,59,48,.06); }
.idx { width: 24px; text-align: center; font-weight: 600; color: var(--ios-text-2); }
.av.sm { width: 36px; height: 36px; font-size: 15px; margin: 0; border: none; }
.main { flex: 1; min-width: 0; }
.pts { width: 52px; text-align: right; font-variant-numeric: tabular-nums; }
.mybar { position: fixed; left: 0; right: 0; max-width: 600px; margin: 0 auto; background: var(--ios-bar); backdrop-filter: blur(20px); -webkit-backdrop-filter: blur(20px); border-top: .5px solid var(--ios-sep); z-index: 9; }
</style>
