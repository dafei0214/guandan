<template>
  <div class="page">
    <div class="large-title">赛事<span class="act" @click="$router.push('/mine/events')">我的报名</span></div>
    <div class="segment">
      <div v-for="t in tabs" :key="t.k" :class="{ on: tab === t.k }" @click="tab = t.k">{{ t.n }}</div>
    </div>
    <template v-if="tab === 'event'">
      <div class="filters"><span v-for="f in evFilters" :key="f.n" class="chip" :class="{ red: evStatus === f.v }" @click="evStatus = f.v; ev.reset()">{{ f.n }}</span></div>
      <div class="filters tag-row"><span v-for="f in tagFilters" :key="f.n" class="chip" :class="{ gold: evTag === f.v }" @click="evTag = f.v; ev.reset()">{{ f.n }}</span></div>
      <van-pull-refresh v-model="ev.state.refreshing" @refresh="ev.onRefresh">
        <van-list v-model:loading="ev.state.loading" :finished="ev.state.finished" finished-text="没有更多了" @load="ev.onLoad">
          <EventCard v-for="e in ev.list" :key="e.id" :e="e" />
          <van-empty v-if="ev.state.finished && !ev.list.length" description="暂无赛事" />
        </van-list>
      </van-pull-refresh>
    </template>
    <template v-else-if="tab === 'course'">
      <div class="filters"><span v-for="f in csFilters" :key="f.n" class="chip" :class="{ red: csType === f.v }" @click="csType = f.v; cs.reset()">{{ f.n }}</span></div>
      <van-pull-refresh v-model="cs.state.refreshing" @refresh="cs.onRefresh">
        <van-list v-model:loading="cs.state.loading" :finished="cs.state.finished" finished-text="没有更多了" @load="cs.onLoad">
          <EventCard v-for="e in cs.list" :key="e.id" :e="e" course />
          <van-empty v-if="cs.state.finished && !cs.list.length" description="暂无课程" />
        </van-list>
      </van-pull-refresh>
    </template>
    <RankingList v-else bottom="calc(50px + env(safe-area-inset-bottom))" />
    <TabBar />
  </div>
</template>
<script setup>
defineOptions({ name: 'Event' })
import { computed, reactive, ref } from 'vue'
import { useList } from '@/utils/useList'
import { useDict } from '@/utils'
import TabBar from '@/components/TabBar.vue'
import EventCard from '@/components/EventCard.vue'
import RankingList from '@/components/RankingList.vue'
const tabs = [{ k: 'event', n: '赛事' }, { k: 'course', n: '认证课程' }, { k: 'rank', n: '排行榜' }]
const tab = ref('event')
const evStatus = ref(null), evTag = ref(null), csType = ref(null)
const evFilters = [{ n: '全部状态', v: null }, { n: '报名中', v: 0 }, { n: '进行中', v: 1 }, { n: '已结束', v: 2 }]
const tagFilters = [{ n: '全部场次', v: null }, { n: '新手场', v: 1 }, { n: '精英赛', v: 2 }, { n: '主题赛', v: 3 }, { n: '联谊赛', v: 4 }, { n: '企业定制', v: 5 }]
const dict = useDict('gd_course_type')
const csFilters = computed(() => [{ n: '全部', v: null }, ...(dict.gd_course_type || []).map(d => ({ n: d.text, v: d.value }))])
const ev = reactive(useList('/app/events', () => ({
  ...(evStatus.value == null ? {} : { status: evStatus.value }),
  ...(evTag.value == null ? {} : { eventTag: evTag.value })
})))
const cs = reactive(useList('/app/courses', () => (csType.value == null ? {} : { courseType: csType.value })))
</script>
<style scoped>
.filters { display: flex; gap: 8px; padding: 0 16px 8px; overflow-x: auto; scrollbar-width: none; }
.filters.tag-row { padding-bottom: 12px; }
.filters .chip { padding: 5px 12px; font-size: 13px; flex-shrink: 0; }
.filters .chip.gold { background: rgba(185, 28, 28, .12); color: #b91c1c; font-weight: 600; border: .5px solid rgba(185, 28, 28, .35); }
</style>
