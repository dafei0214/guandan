<template>
  <div class="page no-tab">
    <NavBar title="掼蛋陪打"><template #right><span class="nav-act" @click="$router.push(logged ? '/mine/coach' : '/login')">我要入驻</span></template></NavBar>
    <div class="hero">
      <div class="ht">专业陪打 · 随约随打</div>
      <div class="hs">凑局补位、实战陪练、赛前集训，按等级明码标价，不满意可评价。</div>
    </div>
    <div class="levels">
      <div class="lv" :class="{ on: level === null }" @click="pick(null)"><b>全部</b><span>{{ total }} 位</span></div>
      <div v-for="l in levels" :key="l.level" class="lv" :class="{ on: level === l.level }" @click="pick(l.level)">
        <b>{{ l.name }}</b><span>¥{{ Number(l.priceHour) }}/时</span>
      </div>
    </div>
    <div class="bar">
      <van-search v-model="keyword" shape="round" placeholder="搜名字、区域、擅长" class="sch" @search="reset" @clear="reset" />
      <van-dropdown-menu class="sort"><van-dropdown-item v-model="sort" :options="sorts" @change="reset" /></van-dropdown-menu>
    </div>
    <van-pull-refresh v-model="state.refreshing" @refresh="onRefresh">
      <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="没有更多了" @load="onLoad">
        <div v-for="c in list" :key="c.id" class="card card-pad coach" @click="$router.push('/coach/' + c.id)">
          <img :src="c.avatar" class="av" />
          <div class="main">
            <div class="r1"><b class="ellipsis">{{ c.name }}</b><span class="chip" :class="LV_COLOR[c.level]">{{ c.levelName }}</span><van-icon v-if="c.recommend" name="fire" color="#ff3b30" /></div>
            <div class="footnote ellipsis"><van-icon name="location-o" /> {{ c.areas.split(/[,，]/).join(' · ') }}</div>
            <div class="tags"><span v-for="t in (c.skills || '').split(/[,，]/).filter(Boolean).slice(0, 3)" :key="t" class="tag">{{ t }}</span></div>
            <div class="r3"><span class="rate"><van-icon name="star" color="#ff9500" /> {{ Number(c.rating).toFixed(1) }}</span><span class="footnote">已陪打 {{ c.orderCount }} 单 · 掼龄 {{ c.playYears || '-' }} 年</span><b class="price">¥{{ Number(c.priceHour) }}<small>/时</small></b></div>
          </div>
        </div>
        <van-empty v-if="state.finished && !list.length" description="暂无符合条件的陪打师" />
      </van-list>
    </van-pull-refresh>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { get } from '@/api/request'
import { getToken } from '@/utils/auth'
import { useList } from '@/utils/useList'
import NavBar from '@/components/NavBar.vue'
const LV_COLOR = { 1: 'gray', 2: 'green', 3: 'orange', 4: 'red' }
const logged = computed(() => !!getToken())
const levels = ref([]), level = ref(null), keyword = ref(''), sort = ref('rating'), total = ref(0)
const sorts = [{ text: '综合评分', value: 'rating' }, { text: '接单最多', value: 'orders' }, { text: '价格从低到高', value: 'priceAsc' }, { text: '价格从高到低', value: 'priceDesc' }]
const { list, state, onLoad, onRefresh, reset } = useList('/app/coach/list', () => ({ level: level.value ?? undefined, keyword: keyword.value || undefined, sort: sort.value }))
function pick(l) { level.value = l; reset() }
onMounted(async () => {
  levels.value = (await get('/app/coach/levels')).data || []
  total.value = (await get('/app/coach/list', { pageSize: 1 })).data.total
})
</script>
<style scoped>
.nav-act { color: var(--ios-red); font-size: 15px; }
.hero { margin: 12px 16px; border-radius: 16px; padding: 16px 18px; color: #fff; background: linear-gradient(135deg, #5856d6, #af52de); box-shadow: 0 10px 24px rgba(88, 86, 214, .25); }
.ht { font-size: 20px; font-weight: 700; margin-bottom: 4px; } .hs { font-size: 13px; opacity: .92; line-height: 1.5; }
.levels { display: flex; gap: 8px; padding: 0 16px; overflow-x: auto; scrollbar-width: none; }
.levels::-webkit-scrollbar { display: none; }
.lv { flex: 0 0 auto; min-width: 72px; padding: 8px 10px; border-radius: 12px; background: var(--ios-card); text-align: center; display: flex; flex-direction: column; gap: 2px; }
.lv b { font-size: 15px; } .lv span { font-size: 12px; color: var(--ios-text-2); }
.lv.on { background: var(--ios-red); color: #fff; } .lv.on span { color: rgba(255,255,255,.85); }
.bar { display: flex; align-items: center; padding: 4px 8px 0 4px; }
.sch { flex: 1; background: transparent; }
.sort { flex: 0 0 120px; }
.sort :deep(.van-dropdown-menu__bar) { background: transparent; box-shadow: none; height: 40px; }
.coach { display: flex; gap: 12px; }
.av { width: 72px; height: 72px; border-radius: 14px; object-fit: cover; flex-shrink: 0; background: var(--ios-fill); }
.main { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; }
.r1 { display: flex; align-items: center; gap: 6px; } .r1 b { font-size: 16px; min-width: 0; }
.r1 .chip { flex-shrink: 0; }
.tags { display: flex; gap: 6px; flex-wrap: wrap; }
.tag { font-size: 11px; padding: 1px 6px; border-radius: 4px; background: var(--ios-fill); color: var(--ios-text-2); }
.r3 { display: flex; align-items: baseline; gap: 8px; }
.rate { font-size: 13px; font-weight: 600; flex-shrink: 0; }
.r3 .footnote { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.price { color: var(--ios-red); font-size: 17px; flex-shrink: 0; } .price small { font-size: 11px; font-weight: 400; }
</style>
