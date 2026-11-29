<template>
  <div class="card ec" @click="$router.push((course ? '/course/' : '/event/') + e.id)">
    <div class="cover"><img :src="e.cover" /><span class="chip st" :class="S[e.status][1]">{{ S[e.status][0] }}</span></div>
    <div class="card-pad">
      <div class="t ellipsis">{{ e.name }}</div>
      <div class="caption ellipsis"><van-icon name="clock-o" /> {{ friendlyTime(e.startTime) }} · <van-icon name="location-o" /> {{ e.baseName }}</div>
      <div class="foot">
        <span class="chip blue">{{ dictLabel(dict, course ? 'gd_course_type' : 'gd_event_type', course ? e.courseType : e.eventType) }}</span>
        <span v-if="course" class="chip gray">{{ e.teacher }} · {{ e.hours }}课时</span>
        <span v-else class="chip orange">冠军 +{{ e.championPoints }} 积分</span>
        <span class="footnote right">{{ e.signupCount }}/{{ course ? e.capacity : e.maxPlayers }} 已报名</span>
      </div>
    </div>
  </div>
</template>
<script setup>
import { computed } from 'vue'
import { friendlyTime, EVENT_STATUS, COURSE_STATUS, useDict, dictLabel } from '@/utils'
const props = defineProps({ e: Object, course: Boolean })
const S = computed(() => (props.course ? COURSE_STATUS : EVENT_STATUS))
const dict = useDict('gd_event_type', 'gd_course_type')
</script>
<style scoped>
.cover { position: relative; } .cover img { width: 100%; aspect-ratio: 16 / 7; object-fit: cover; display: block; }
.st { position: absolute; left: 12px; top: 12px; backdrop-filter: blur(10px); background: rgba(255,255,255,.85) !important; }
:global(html.dark) .st { background: rgba(28,28,30,.85) !important; }
.t { font-size: 17px; font-weight: 600; margin-bottom: 4px; }
.foot { display: flex; gap: 6px; align-items: center; margin-top: 10px; }
.right { margin-left: auto; }
</style>
