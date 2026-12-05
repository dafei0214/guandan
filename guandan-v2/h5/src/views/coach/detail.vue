<template>
  <div class="page no-tab">
    <NavBar />
    <template v-if="d">
      <div class="head">
        <img :src="c.avatar" class="av" @click="c.avatar && showImagePreview([c.avatar])" />
        <div class="hm">
          <div class="r1"><h2 class="ellipsis">{{ c.name }}</h2><span class="chip" :class="LV_COLOR[c.level]">{{ c.levelName }}</span></div>
          <div class="footnote">{{ c.gender === 1 ? '男' : c.gender === 2 ? '女' : '' }}{{ c.city ? ' · ' + c.city : '' }}{{ c.playYears ? ' · 掼龄 ' + c.playYears + ' 年' : '' }}</div>
          <div class="kpis">
            <div><b>{{ Number(c.rating).toFixed(1) }}</b><span>评分</span></div>
            <div><b>{{ c.ratingCount }}</b><span>评价</span></div>
            <div><b>{{ c.orderCount }}</b><span>已陪打</span></div>
          </div>
        </div>
      </div>
      <div v-if="c.status === 3" class="notice"><van-icon name="info-o" /> 陪打师暂停接单中</div>

      <div class="card card-pad price-card">
        <div><b class="pr">¥{{ Number(lv?.priceHour || c.priceHour) }}</b><span class="footnote"> / 小时 · {{ lv?.minHours || 2 }} 小时起约</span></div>
        <div class="footnote">{{ lv?.description }}</div>
      </div>

      <template v-if="photos.length">
        <div class="section-title">照片</div>
        <div class="photos"><img v-for="(p, i) in photos" :key="p" :src="p" @click="showImagePreview({ images: photos, startPosition: i })" /></div>
      </template>

      <div class="section-title">战绩</div>
      <div class="card card-pad">
        <div v-if="d.stats.rankLevel" class="stats">
          <div><b :style="{ color: RANK_COLORS[d.stats.rankLevel] }">{{ RANKS[d.stats.rankLevel] }}</b><span>段位</span></div>
          <div><b>{{ d.stats.points }}</b><span>积分</span></div>
          <div><b>{{ d.stats.matchCount }}</b><span>参赛</span></div>
          <div><b>{{ d.stats.creditScore }}</b><span>信用</span></div>
        </div>
        <div v-else class="footnote">TA 设置了隐藏平台战绩</div>
        <div v-if="honors.length" class="honors">
          <div v-for="h in honors" :key="h" class="hn"><van-icon name="medal-o" color="#ff9500" /> {{ h }}</div>
        </div>
      </div>

      <div class="section-title">能力</div>
      <div class="card card-pad">
        <div v-for="a in abilities" :key="a[0]" class="ab"><span>{{ a[0] }}</span><van-progress :percentage="a[1] || 0" :show-pivot="false" stroke-width="8" color="linear-gradient(90deg,#ff9500,#ff3b30)" /><b>{{ a[1] ?? '-' }}</b></div>
        <div v-if="skills.length" class="tags"><span v-for="t in skills" :key="t" class="tag">{{ t }}</span></div>
      </div>

      <div class="section-title">介绍与才艺</div>
      <div class="card card-pad text">
        <div>{{ c.intro || '暂无介绍' }}</div>
        <div v-if="c.talents" class="tal"><van-icon name="music-o" /> 才艺：{{ c.talents }}</div>
      </div>

      <div class="section-title">可预约时间与区域</div>
      <van-cell-group inset>
        <van-cell title="可约星期"><template #value><span class="wk"><i v-for="n in 7" :key="n" :class="{ on: wd.includes(n) }">{{ '一二三四五六日'[n - 1] }}</i></span></template></van-cell>
        <van-cell title="每日时段" :value="c.timeStart + ' - ' + c.timeEnd" />
        <van-cell title="陪打区域" :label="c.areas.split(/[,，]/).join(' · ')" />
      </van-cell-group>

      <div class="section-title">收费标准 <span class="footnote">平台统一定价</span></div>
      <div class="card">
        <div v-for="l in levels" :key="l.level" class="lvrow" :class="{ cur: l.level === c.level }">
          <span class="chip" :class="LV_COLOR[l.level]">{{ l.name }}</span><span class="footnote ellipsis">{{ l.requirement }}</span><b>¥{{ Number(l.priceHour) }}/时</b>
        </div>
      </div>

      <div class="section-title">牌友评价 <span class="footnote">{{ c.ratingCount }} 条</span></div>
      <div class="card">
        <div v-for="(r, i) in d.reviews" :key="i" class="rv">
          <div class="rt"><b>{{ r.name }}</b><van-rate :model-value="r.rating" readonly size="12" color="#ff9500" void-color="#ddd" /><span class="footnote">{{ fmt(r.time, 'M月D日') }} · {{ r.hours }} 小时</span></div>
          <div class="rc">{{ r.review || '默认好评' }}</div>
        </div>
        <van-empty v-if="!d.reviews.length" image-size="60" description="还没有评价" />
      </div>
      <div style="height:84px" />
      <div class="bottom-bar">
        <van-button v-if="d.mine" round block type="primary" @click="$router.push('/mine/coach')">进入陪打工作台</van-button>
        <van-button v-else round block type="primary" :disabled="c.status !== 1" @click="book">{{ c.status === 1 ? '立即预约' : '暂停接单' }}</van-button>
      </div>
    </template>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showImagePreview } from 'vant'
import { get } from '@/api/request'
import { getToken } from '@/utils/auth'
import { fmt, RANKS, RANK_COLORS } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const LV_COLOR = { 1: 'gray', 2: 'green', 3: 'orange', 4: 'red' }
const route = useRoute(), router = useRouter()
const d = ref(null), levels = ref([])
const c = computed(() => d.value.coach), lv = computed(() => d.value.level)
const photos = computed(() => (c.value.photos || '').split(',').filter(Boolean))
const honors = computed(() => (c.value.honors || '').split('\n').map(s => s.trim()).filter(Boolean))
const skills = computed(() => (c.value.skills || '').split(/[,，]/).filter(Boolean))
const wd = computed(() => (c.value.weekdays || '').split(',').map(Number))
const abilities = computed(() => [['牌技', c.value.abilitySkill], ['配合', c.value.abilityCoop], ['讲解', c.value.abilityTeach], ['心态', c.value.abilityMind]])
function book() {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  router.push('/coach/' + c.value.id + '/book')
}
onMounted(async () => {
  d.value = (await get('/app/coach/' + route.params.id)).data
  levels.value = (await get('/app/coach/levels')).data || []
})
</script>
<style scoped>
.head { display: flex; gap: 14px; padding: 16px 20px 8px; align-items: center; }
.av { width: 88px; height: 88px; border-radius: 50%; object-fit: cover; flex-shrink: 0; box-shadow: 0 6px 16px rgba(0,0,0,.12); }
.hm { flex: 1; min-width: 0; }
.r1 { display: flex; align-items: center; gap: 8px; } .r1 h2 { margin: 0; font-size: 22px; min-width: 0; } .r1 .chip { flex-shrink: 0; }
.kpis { display: flex; gap: 20px; margin-top: 8px; }
.kpis div, .stats div { display: flex; flex-direction: column; } .kpis b { font-size: 18px; } .kpis span, .stats span { font-size: 12px; color: var(--ios-text-2); }
.notice { margin: 4px 16px; padding: 8px 12px; border-radius: 10px; background: rgba(255,149,0,.12); color: var(--ios-orange); font-size: 13px; }
.price-card .pr { color: var(--ios-red); font-size: 26px; }
.photos { display: flex; gap: 8px; padding: 0 16px; overflow-x: auto; scrollbar-width: none; }
.photos img { width: 150px; height: 112px; border-radius: 12px; object-fit: cover; flex-shrink: 0; }
.stats { display: grid; grid-template-columns: repeat(4, 1fr); text-align: center; } .stats b { font-size: 17px; }
.honors { margin-top: 12px; display: flex; flex-direction: column; gap: 6px; } .hn { font-size: 14px; }
.ab { display: flex; align-items: center; gap: 10px; margin-bottom: 10px; font-size: 14px; }
.ab span { width: 32px; flex-shrink: 0; color: var(--ios-text-2); } .ab .van-progress { flex: 1; } .ab b { width: 28px; text-align: right; font-variant-numeric: tabular-nums; }
.tags { display: flex; gap: 6px; flex-wrap: wrap; margin-top: 4px; }
.tag { font-size: 12px; padding: 2px 8px; border-radius: 6px; background: rgba(255,59,48,.1); color: var(--ios-red); }
.text { line-height: 1.65; font-size: 15px; white-space: pre-wrap; } .tal { margin-top: 8px; font-size: 14px; color: var(--ios-text-2); }
.wk { display: inline-flex; gap: 4px; } .wk i { font-style: normal; width: 22px; height: 22px; border-radius: 50%; font-size: 12px; display: inline-flex; align-items: center; justify-content: center; background: var(--ios-fill); color: var(--ios-text-3); }
.wk i.on { background: var(--ios-red); color: #fff; }
.lvrow { display: flex; align-items: center; gap: 10px; padding: 12px 16px; position: relative; }
.lvrow + .lvrow::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.lvrow .footnote { flex: 1; min-width: 0; } .lvrow b { flex-shrink: 0; } .lvrow.cur { background: rgba(255,59,48,.06); }
.rv { padding: 12px 16px; position: relative; } .rv + .rv::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.rt { display: flex; align-items: center; gap: 8px; } .rt .footnote { margin-left: auto; } .rc { margin-top: 4px; font-size: 14px; line-height: 1.5; }
</style>
