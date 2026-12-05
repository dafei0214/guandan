<template>
  <div class="page">
    <div class="large-title">约搭子<span class="act" @click="$router.push('/match/my')">我的约局</span></div>
    <div class="dates">
      <div class="dt rec" :class="{ on: date === 'rec' }" @click="pickRec"><span class="w">为你</span><span class="n"><van-icon name="fire" /></span></div>
      <div v-for="d in dates" :key="d.v" class="dt" :class="{ on: date === d.v }" @click="pick(d.v)">
        <span class="w">{{ d.w }}</span><span class="n">{{ d.n }}</span>
      </div>
    </div>
    <template v-if="date === 'rec'">
      <p class="footnote rtip">按距离、你常约的时段、段位、牌友是否已报名、是否即将成局综合推荐</p>
      <van-pull-refresh v-model="recLoading" @refresh="pickRec">
        <MatchCard v-for="x in recList" :key="x.id" :m="x" />
        <van-empty v-if="recLoaded && !recList.length" image="search" description="暂时没有适合你的约局，发起一局吧" />
        <div style="height:16px" />
      </van-pull-refresh>
    </template>
    <van-dropdown-menu v-show="date !== 'rec'" active-color="#ff3b30" class="filters">
      <van-dropdown-item v-model="baseId" :options="baseOpts" @change="reset" />
      <van-dropdown-item v-model="status" :options="statusOpts" @change="reset" />
    </van-dropdown-menu>
    <van-pull-refresh v-show="date !== 'rec'" v-model="state.refreshing" @refresh="onRefresh">
      <van-list v-model:loading="state.loading" :finished="finished" finished-text="没有更多了" v-model:error="state.error" error-text="加载失败，点击重试" @load="onLoad">
        <div style="height:8px" />
        <MatchCard v-for="m in list" :key="m.id" :m="m" />
        <van-empty v-if="finished && !list.length" image="search" description="暂无约局，来发起第一局吧" />
      </van-list>
    </van-pull-refresh>
    <div class="fab" @click="$router.push('/match/create')"><van-icon name="plus" /></div>
    <TabBar />
  </div>
</template>
<script setup>
defineOptions({ name: 'Match' })
import { computed, onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import { get } from '@/api/request'
import { getLocation } from '@/utils'
import { useList } from '@/utils/useList'
import MatchCard from '@/components/MatchCard.vue'
import TabBar from '@/components/TabBar.vue'
const date = ref('')
const baseId = ref(0)
const status = ref(-1)
const baseOpts = ref([{ text: '全部基地', value: 0 }])
const statusOpts = [{ text: '招募中/已满员', value: -1 }, { text: '招募中', value: 0 }, { text: '已满员', value: 1 }, { text: '已结束', value: 2 }]
const W = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
const dates = computed(() => [{ v: '', w: '全部', n: '' }, ...Array.from({ length: 7 }, (_, i) => {
  const d = dayjs().add(i, 'day')
  return { v: d.format('YYYY-MM-DD'), w: i === 0 ? '今天' : i === 1 ? '明天' : W[d.day()], n: d.date() }
})])
const { list, state, onLoad, onRefresh, reset } = useList('/app/match/list', () => ({
  date: date.value && date.value !== 'rec' ? date.value : undefined, baseId: baseId.value || undefined, status: status.value >= 0 ? status.value : undefined
}))
const finished = computed(() => state.finished)
const pick = v => { date.value = v; reset() }
const recList = ref([]), recLoading = ref(false), recLoaded = ref(false)
async function pickRec() {
  date.value = 'rec'
  const loc = await getLocation()
  try { recList.value = (await get('/app/match/recommend', { limit: 15, ...(loc || {}) })).data } finally { recLoading.value = false; recLoaded.value = true }
}
onMounted(async () => {
  const r = await get('/app/bases', { pageSize: 50 })
  baseOpts.value.push(...r.data.records.map(b => ({ text: b.name, value: b.id })))
})
</script>
<style scoped>
.dates { display: flex; gap: 8px; overflow-x: auto; padding: 4px 16px 10px; scrollbar-width: none; }
.dates::-webkit-scrollbar { display: none; }
.dt { flex: 0 0 auto; min-width: 48px; padding: 6px 8px; border-radius: 12px; background: var(--ios-card); display: flex; flex-direction: column; align-items: center; font-size: 12px; color: var(--ios-text-2); }
.dt .n { font-size: 17px; font-weight: 600; color: var(--ios-text); min-height: 4px; }
.dt.on { background: var(--ios-red); color: rgba(255,255,255,.85); } .dt.on .n { color: #fff; }
.dt.rec .n { color: #ff9500; } .dt.rec.on .n { color: #fff; }
.rtip { margin: 0 20px 8px; }
.filters { margin: 0 16px; border-radius: 12px; overflow: hidden; }
.filters :deep(.van-dropdown-menu__bar) { box-shadow: none; background: var(--ios-card); height: 42px; }
.fab { position: fixed; right: max(20px, calc(50vw - 280px)); bottom: calc(76px + env(safe-area-inset-bottom)); width: 56px; height: 56px; border-radius: 50%; background: var(--ios-red); color: #fff; font-size: 28px; display: flex; align-items: center; justify-content: center; box-shadow: 0 8px 20px rgba(255,59,48,.4); z-index: 5; }
</style>
