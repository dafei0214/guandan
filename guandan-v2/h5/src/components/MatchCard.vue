<template>
  <div class="card match-card" @click="$router.push('/match/' + m.id)">
    <div class="top">
      <div class="time">
        <div class="d">{{ friendlyTime(m.startTime).split(' ').slice(0, -1).join(' ') }}</div>
        <div class="h">{{ m.startTime?.slice(11, 16) }}</div>
      </div>
      <div class="main">
        <div class="title ellipsis">{{ m.title }}</div>
        <div class="caption ellipsis"><van-icon name="location-o" /> {{ m.baseName }}</div>
        <div class="tags">
          <span class="chip" :class="MATCH_STATUS[m.status][1]">{{ MATCH_STATUS[m.status][0] }}</span>
          <span v-if="m.levelLimit" class="chip blue">{{ RANKS[m.levelLimit] }}及以上</span>
          <span class="chip">{{ m.duration }}小时</span>
        </div>
      </div>
      <div class="seats">
        <div class="ring" :style="{ '--p': (m.joinedCount / m.maxPlayers) * 100 }"><span>{{ m.joinedCount }}/{{ m.maxPlayers }}</span></div>
        <div class="footnote">{{ m.status === 0 ? '差' + (m.maxPlayers - m.joinedCount) + '人' : '人数' }}</div>
      </div>
    </div>
    <div v-if="m.reasons?.length" class="why"><van-icon name="fire-o" /><span v-for="r in m.reasons" :key="r" class="rs">{{ r }}</span></div>
    <div class="foot footnote">发起人 {{ m.creatorName }}<span v-if="m.distance != null" class="dist">{{ m.distance < 0.5 ? '就在附近' : m.distance + 'km' }}</span></div>
  </div>
</template>
<script setup>
import { friendlyTime, MATCH_STATUS, RANKS } from '@/utils'
defineProps({ m: Object })
</script>
<style scoped>
.match-card { padding: 14px 16px 10px; }
.top { display: flex; gap: 12px; align-items: center; }
.time { width: 62px; text-align: center; flex-shrink: 0; border-right: .5px solid var(--ios-sep); padding-right: 10px; }
.time .d { font-size: 12px; color: var(--ios-text-2); }
.time .h { font-size: 20px; font-weight: 700; margin-top: 2px; }
.main { flex: 1; min-width: 0; }
.title { font-size: 16px; font-weight: 600; margin-bottom: 3px; }
.tags { display: flex; gap: 6px; margin-top: 6px; flex-wrap: wrap; }
.seats { text-align: center; flex-shrink: 0; }
.ring { width: 46px; height: 46px; border-radius: 50%; background: conic-gradient(var(--ios-red) calc(var(--p) * 1%), var(--ios-fill) 0); display: flex; align-items: center; justify-content: center; margin-bottom: 2px; }
.ring span { width: 38px; height: 38px; border-radius: 50%; background: var(--ios-card); display: flex; align-items: center; justify-content: center; font-size: 12px; font-weight: 600; }
.why { display: flex; flex-wrap: wrap; align-items: center; gap: 4px 6px; margin-top: 8px; font-size: 12px; color: var(--ios-orange, #ff9500); }
.why .rs { background: rgba(255,149,0,.12); border-radius: 6px; padding: 1px 6px; }
.dist { float: right; }
.foot { margin-top: 8px; padding-top: 8px; border-top: .5px solid var(--ios-sep); }
</style>
