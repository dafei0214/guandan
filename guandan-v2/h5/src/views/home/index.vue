<template>
  <div class="page">
    <!-- 顶部品牌 + 城市切换（BP §7.2 三秒决策第一屏） -->
    <div class="large-title home-hd">
      <div class="hd-left">
        <div class="hd-top-meta">
          <span class="city-pill" @click="showCity = true">
            <van-icon name="location" size="13" /> {{ activeCity }} <van-icon name="arrow-down" size="11" />
          </span>
          <span class="caption" style="font-size:12px">{{ today }}</span>
        </div>
        <div class="brand-row"><img src="/logo.png" class="brand-logo" alt="山城约掼" /><span>山城约掼</span></div>
      </div>
      <van-icon name="search" size="24" color="var(--ios-red)" @click="$router.push('/bases')" />
    </div>

    <van-pull-refresh v-model="refreshing" @refresh="load">
      <!-- 最近认证门店直达条（默认重庆两江东方蔚莱旗舰店） -->
      <div v-if="data.nearestBase" class="near-bar" @click="$router.push('/base/' + data.nearestBase.id)">
        <div class="nb-badge">最近门店</div>
        <div class="nb-mid">
          <div class="nb-name ellipsis">{{ data.nearestBase.name }}</div>
          <div class="nb-sub ellipsis">
            {{ data.nearestBase.tableCount }} 张赛台 · {{ data.nearestBase.businessHours }}
            <template v-if="data.nearestBase.distance != null"> · {{ data.nearestBase.distance < 0.5 ? '就在附近' : data.nearestBase.distance + 'km' }}</template>
          </div>
        </div>
        <span class="nb-go">进店 ›</span>
      </div>

      <!-- BP §7.2「三秒决策」双主操作大按钮：寻找牌局 / 发起牌局 -->
      <div class="hero-cta">
        <div class="cta find" @click="$router.push('/match')">
          <div class="cta-top">
            <van-icon name="friends" size="22" />
            <span v-if="data.recruiting" class="cta-badge">{{ data.recruiting }} 局招募中</span>
          </div>
          <div class="cta-t">寻找牌局</div>
          <div class="cta-s">拼桌 · 饭闲局 · 实时成局</div>
        </div>
        <div class="cta create" @click="goCreateMatch">
          <div class="cta-top">
            <van-icon name="add" size="22" />
            <span class="cta-tag">10秒组局</span>
          </div>
          <div class="cta-t">发起牌局</div>
          <div class="cta-s">选门店 · 设水平 · 邀搭子</div>
        </div>
      </div>

      <van-swipe class="banner" :autoplay="4000" indicator-color="#fff">
        <van-swipe-item v-for="b in data.banners" :key="b.id" @click="openBanner(b)">
          <img :src="b.image" class="banner-img" :alt="b.title" />
        </van-swipe-item>
      </van-swipe>

      <div class="quick">
        <div v-for="q in visibleQuicks" :key="q.t" class="q" @click="go(q.to)">
          <div class="qi" :style="{ background: q.c }"><van-icon :name="q.i" /></div>
          <span>{{ q.t }}</span>
        </div>
      </div>

      <div class="v25-strip">
        <div v-for="s in visibleV25Links" :key="s.t" class="vs-pill" @click="go(s.to)">
          <van-icon :name="s.i" :color="s.c" size="16" /><span>{{ s.t }}</span>
        </div>
      </div>

      <!-- 平台简介 / 权威知识库 / AI 助手快捷矩阵 -->
      <div class="v30-bar">
        <div class="v30-card intro" @click="go('/about')">
          <div class="v30-t"><van-icon name="medal" /> <span>平台简介</span></div>
          <small>沙坪坝区掼牌协会</small>
        </div>
        <div class="v30-card kb" @click="go('/kb')">
          <div class="v30-t"><van-icon name="notes-o" /> <span>权威知识库</span></div>
          <small>规则·判罚·答题赚豆</small>
        </div>
        <div class="v30-card ai" @click="go('/ai')">
          <div class="v30-t"><van-icon name="chat" /> <span>AI 助手</span></div>
          <small>秒查条款与判罚</small>
        </div>
      </div>

      <template v-if="data.nearby?.length">
        <div class="section-title">即将开局推荐<span class="more" @click="$router.push('/match')">更多</span></div>
        <div class="hscroll">
          <div v-for="x in data.nearby" :key="x.id" class="nb" @click="$router.push('/match/' + x.id)">
            <div class="nt"><b>{{ x.startTime.slice(11, 16) }}</b><span class="footnote">{{ friendlyTime(x.startTime).split(' ')[0] }}</span>
              <span class="left">差{{ x.maxPlayers - x.joinedCount }}人</span></div>
            <div class="ellipsis t">{{ x.title }}</div>
            <div class="footnote ellipsis"><van-icon name="location-o" /> {{ x.baseName }}<template v-if="x.distance != null"> · {{ x.distance < 0.5 ? '就在附近' : x.distance + 'km' }}</template></div>
          </div>
        </div>
      </template>

      <div class="section-title">热门赛事<span class="more" @click="$router.push('/event')">全部</span></div>
      <div class="hscroll">
        <div v-for="e in data.events" :key="e.id" class="ev" @click="$router.push('/event/' + e.id)">
          <img :src="e.cover" /><div class="evb"><div class="ellipsis t">{{ e.name }}</div><div class="footnote">{{ friendlyTime(e.startTime) }} · {{ e.baseName }}</div></div>
        </div>
      </div>

      <div class="section-title">{{ activeCity === '全部' ? '全国认证基地' : activeCity + '认证基地' }}<span class="more" @click="$router.push('/bases')">全部</span></div>
      <div class="card">
        <div v-for="b in data.bases" :key="b.id" class="base" @click="$router.push('/base/' + b.id)">
          <img :src="b.cover" class="bimg" />
          <div class="bmain">
            <div class="t ellipsis">{{ b.name }}</div>
            <div class="caption ellipsis">{{ b.address }}</div>
            <div class="footnote">{{ b.businessHours }} · {{ b.tableCount }}张赛台<span v-if="b.distance != null"> · {{ b.distance }}km</span></div>
          </div>
          <van-icon name="arrow" color="var(--ios-text-3)" />
        </div>
      </div>

      <div class="comp-ft" @click="$router.push('/mine/compliance')">
        <div>{{ data.notice }}</div>
        <div class="comp-sub">退款规则 · 隐私逐项说明 · GB-GP 18级标准声明 ›</div>
      </div>
    </van-pull-refresh>

    <!-- 城市切换弹窗 -->
    <van-popup v-model:show="showCity" round position="bottom" closeable :style="{ padding: '16px 16px 26px' }">
      <div style="font-size:16px;font-weight:800;text-align:center;margin-bottom:12px">选择所在城市</div>
      <div class="city-grid">
        <div v-for="c in cityOptions" :key="c" class="cg-item" :class="{ on: activeCity === c }" @click="pickCity(c)">
          {{ c }}
        </div>
      </div>
    </van-popup>

    <TabBar />
  </div>
</template>
<script setup>
defineOptions({ name: 'Home' })
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { get } from '@/api/request'
import { getToken } from '@/utils/auth'
import { friendlyTime, getLocation } from '@/utils'
import { useUserStore } from '@/store/user'
import { useComplianceStore } from '@/store/compliance'
import TabBar from '@/components/TabBar.vue'

const router = useRouter()
const user = useUserStore()
const comp = useComplianceStore()
const data = ref({ banners: [], bases: [], events: [], cities: ['重庆市'], nearestBase: null })
const activeCity = ref(localStorage.getItem('scyg_city') || '重庆市')
const showCity = ref(false)
const refreshing = ref(false)
const today = computed(() => dayjs().format('M月D日') + ' ' + ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六'][dayjs().day()])

const allQuicks = [
  { t: '约搭子', i: 'friends', c: 'linear-gradient(135deg,#ff6b5e,#ff3b30)', to: '/match' },
  { t: '掼蛋陪打', i: 'service-o', c: 'linear-gradient(135deg,#a78bfa,#5856d6)', to: '/coach', mod: 'coach' },
  { t: '排行榜', i: 'bar-chart-o', c: 'linear-gradient(135deg,#ffd60a,#ff9500)', to: '/ranking' },
  { t: '场馆月/年卡', i: 'vip-card-o', c: 'linear-gradient(135deg,#d4a35a,#a8742f)', to: '/mine/member' },
  { t: '周边商家', i: 'shop-o', c: 'linear-gradient(135deg,#5ac8fa,#007aff)', to: '/mall', mod: 'shop' },
  { t: '掼蛋学堂', i: 'notes-o', c: 'linear-gradient(135deg,#7ee08a,#28a745)', to: '/school' },
  { t: '拼团开卡', i: 'fire-o', c: 'linear-gradient(135deg,#ff6b8a,#ff2d55)', to: '/activity', mod: 'promo' },
  { t: '签到领豆', i: 'gold-coin-o', c: 'linear-gradient(135deg,#ffb340,#ff9500)', to: '/mine/tasks' },
  { t: '记分本', i: 'records-o', c: 'linear-gradient(135deg,#d08cff,#af52de)', to: '/score' },
  { t: '供应商城', i: 'bag-o', c: 'linear-gradient(135deg,#ff453a,#c8102e)', to: '/shop', mod: 'shop' }
]
const visibleQuicks = computed(() => allQuicks.filter(q => !q.mod || comp.modules?.[q.mod] !== false))

const allV25Links = [
  { t: '附近发现', i: 'aim', c: '#ff3b30', to: '/nearby' },
  { t: '俱乐部/门店', i: 'cluster-o', c: '#007aff', to: '/orgs' },
  { t: '名师裁判', i: 'certificate', c: '#ff9500', to: '/instructors' },
  { t: '集赞领券', i: 'good-job-o', c: '#34c759', to: '/activity/likes', mod: 'promo' }
]
const visibleV25Links = computed(() => allV25Links.filter(s => !s.mod || comp.modules?.[s.mod] !== false))
const cityOptions = computed(() => [...(data.value.cities || ['重庆市']), '全部'])

const go = to => router.push(to)
const goCreateMatch = () => router.push(getToken() ? '/match/create' : { path: '/login', query: { redirect: '/match/create' } })
function openBanner(b) {
  if (b.linkType === 1) router.push('/event/' + b.linkValue)
  else if (b.linkType === 2) router.push('/course/' + b.linkValue)
  else if (b.linkType === 3) router.push('/base/' + b.linkValue)
  else if (b.linkType === 4 && b.linkValue) location.href = b.linkValue
  else router.push(comp.modules.promo ? '/mine/invite' : '/about')
}
function pickCity(c) {
  activeCity.value = c
  localStorage.setItem('scyg_city', c)
  showCity.value = false
  load()
}
async function load() {
  const [loc] = await Promise.all([getLocation(), comp.load(true)])
  const params = { ...(loc || {}), city: activeCity.value }
  const r = await get('/app/home', params)
  data.value = r.data
  if (!localStorage.getItem('scyg_city') && r.data?.defaultCity) activeCity.value = r.data.defaultCity
  refreshing.value = false
  user.load()
}
onMounted(load)
</script>
<style scoped>
.home-hd { align-items: center; }
.hd-top-meta { display: flex; align-items: center; gap: 8px; }
.city-pill { display: inline-flex; align-items: center; gap: 3px; font-size: 12px; font-weight: 700; color: #991b1b; background: rgba(200,16,46,.1); padding: 2px 9px; border-radius: 99px; cursor: pointer; }
.brand-row { display: flex; align-items: center; gap: 9px; margin-top: 4px; }
.brand-logo { width: 32px; height: 32px; border-radius: 9px; object-fit: cover; box-shadow: 0 3px 10px rgba(200, 16, 46, .28); }
.near-bar { margin: 4px 16px 10px; padding: 9px 12px; border-radius: 12px; background: var(--ios-card); display: flex; align-items: center; gap: 9px; box-shadow: 0 2px 8px rgba(15,23,42,.05); cursor: pointer; }
.nb-badge { font-size: 10px; font-weight: 800; color: #fff; background: linear-gradient(135deg,#c81e1e,#991b1b); padding: 2px 6px; border-radius: 6px; flex-shrink: 0; }
.nb-mid { flex: 1; min-width: 0; }
.nb-name { font-size: 13.5px; font-weight: 700; }
.nb-sub { font-size: 11px; color: var(--ios-text-3); margin-top: 1px; }
.nb-go { font-size: 12px; font-weight: 600; color: #c81e1e; flex-shrink: 0; }
.hero-cta { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; padding: 0 16px 12px; }
.cta { border-radius: 16px; padding: 13px 14px; color: #fff; cursor: pointer; box-shadow: 0 6px 16px rgba(15,23,42,.12); }
.cta.find { background: linear-gradient(135deg, #dc2626, #991b1b); }
.cta.create { background: linear-gradient(135deg, #1f2937, #0f172a); color: #fef3c7; }
.cta-top { display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px; }
.cta-badge { font-size: 10.5px; font-weight: 700; padding: 1px 7px; border-radius: 99px; background: rgba(255,255,255,.22); color: #fff; }
.cta-tag { font-size: 10.5px; font-weight: 700; padding: 1px 7px; border-radius: 99px; background: rgba(251,191,36,.22); color: #fde68a; }
.cta-t { font-size: 17px; font-weight: 800; letter-spacing: .3px; }
.cta-s { font-size: 11px; opacity: .88; margin-top: 2px; }
.banner { margin: 0 16px; border-radius: 16px; overflow: hidden; aspect-ratio: 750 / 320; }
.banner-img { width: 100%; height: 100%; object-fit: cover; display: block; }
.quick { display: grid; grid-template-columns: repeat(5, 1fr); row-gap: 14px; padding: 16px 8px 10px; }
.q { display: flex; flex-direction: column; align-items: center; gap: 6px; font-size: 12px; }
.qi { width: 46px; height: 46px; border-radius: 14px; color: #fff; font-size: 22px; display: flex; align-items: center; justify-content: center; box-shadow: 0 6px 14px rgba(0,0,0,.12); }
.v30-bar { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; padding: 0 16px 10px; }
.v30-card { border-radius: 12px; padding: 9px 10px; color: #fff; display: flex; flex-direction: column; gap: 2px; box-shadow: 0 4px 12px rgba(15,23,42,.1); cursor: pointer; }
.v30-card.intro { background: linear-gradient(135deg, #b91c1c, #7f1d1d); }
.v30-card.kb { background: linear-gradient(135deg, #d97706, #b45309); }
.v30-card.ai { background: linear-gradient(135deg, #4f46e5, #2563eb); }
.v30-t { display: flex; align-items: center; gap: 4px; font-size: 13px; font-weight: 800; }
.v30-card small { font-size: 10px; opacity: .9; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.v25-strip { display: grid; grid-template-columns: repeat(auto-fit, minmax(72px, 1fr)); gap: 8px; padding: 2px 16px 8px; }
.vs-pill { background: var(--ios-card); border-radius: 11px; padding: 8px 4px; display: flex; align-items: center; justify-content: center; gap: 4px; font-size: 12px; font-weight: 600; box-shadow: 0 1px 4px rgba(0,0,0,.04); cursor: pointer; }
.hscroll { display: flex; gap: 12px; overflow-x: auto; padding: 0 16px 4px; scrollbar-width: none; }
.hscroll::-webkit-scrollbar { display: none; }
.nb { flex: 0 0 62%; background: var(--ios-card); border-radius: 14px; padding: 12px 14px; min-width: 0; }
.nb .nt { display: flex; align-items: baseline; gap: 6px; margin-bottom: 4px; } .nb .nt b { font-size: 20px; }
.nb .left { margin-left: auto; font-size: 12px; color: var(--ios-red); background: rgba(255,59,48,.1); border-radius: 6px; padding: 1px 6px; }
.nb .t { font-weight: 600; margin-bottom: 2px; }
.ev { flex: 0 0 72%; background: var(--ios-card); border-radius: 14px; overflow: hidden; }
.ev img { width: 100%; aspect-ratio: 3 / 2; object-fit: cover; display: block; max-height: 150px; }
.evb { padding: 10px 12px; } .evb .t { font-weight: 600; margin-bottom: 2px; }
.base { display: flex; align-items: center; gap: 12px; padding: 12px 16px; position: relative; }
.base + .base::before { content: ''; position: absolute; top: 0; left: 92px; right: 0; border-top: .5px solid var(--ios-sep); }
.bimg { width: 64px; height: 64px; border-radius: 12px; object-fit: cover; flex-shrink: 0; }
.bmain { flex: 1; min-width: 0; }
.bmain .t { font-size: 15px; font-weight: 600; margin-bottom: 2px; }
.comp-ft { text-align: center; padding: 14px 18px 20px; font-size: 11.5px; color: var(--ios-text-3); line-height: 1.6; cursor: pointer; }
.comp-sub { color: #b91c1c; margin-top: 2px; font-weight: 600; }
.city-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
.cg-item { text-align: center; padding: 10px 6px; border-radius: 10px; background: var(--ios-bg); font-size: 14px; font-weight: 600; cursor: pointer; }
.cg-item.on { background: #fef2f2; color: #c81e1e; border: 1px solid #dc2626; }
</style>
