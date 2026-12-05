<template>
  <div class="page">
    <div class="large-title">
      <div>
        <div class="caption" style="font-size:13px;font-weight:600">{{ today }}</div>
        <div class="brand-row"><img src="/logo.png" class="brand-logo" alt="山城约掼" /><span>山城约掼</span></div>
      </div>
      <van-icon name="search" size="24" color="var(--ios-red)" @click="$router.push('/bases')" />
    </div>
    <van-pull-refresh v-model="refreshing" @refresh="load">
      <van-swipe class="banner" :autoplay="4000" indicator-color="#fff">
        <van-swipe-item v-for="b in data.banners" :key="b.id" @click="openBanner(b)">
          <img :src="b.image" class="banner-img" :alt="b.title" />
        </van-swipe-item>
      </van-swipe>
      <div class="quick">
        <div v-for="q in quicks" :key="q.t" class="q" @click="go(q.to)">
          <div class="qi" :style="{ background: q.c }"><van-icon :name="q.i" /></div>
          <span>{{ q.t }}</span>
        </div>
      </div>
      <div class="v25-strip">
        <div v-for="s in v25Links" :key="s.t" class="vs-pill" @click="go(s.to)">
          <van-icon :name="s.i" :color="s.c" size="16" /><span>{{ s.t }}</span>
        </div>
      </div>
      <!-- v3.0 平台简介 / 权威知识库 / AI 助手快捷矩阵 -->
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
      <div v-if="data.recruiting" class="card card-pad live" @click="$router.push('/match')">
        <span class="dot" /> <b>{{ data.recruiting }}</b>&nbsp;个约局正在招募搭子 <van-icon name="arrow" class="ml" />
      </div>
      <template v-if="data.nearby?.length">
        <div class="section-title">附近即将开局<span class="more" @click="$router.push('/match')">更多</span></div>
        <div class="hscroll">
          <div v-for="x in data.nearby" :key="x.id" class="nb" @click="$router.push('/match/' + x.id)">
            <div class="nt"><b>{{ x.startTime.slice(11, 16) }}</b><span class="footnote">{{ friendlyTime(x.startTime).split(' ')[0] }}</span>
              <span class="left">差{{ x.maxPlayers - x.joinedCount }}人</span></div>
            <div class="ellipsis t">{{ x.title }}</div>
            <div class="footnote ellipsis"><van-icon name="location-o" /> {{ x.baseName }}<template v-if="x.distance != null"> · {{ x.distance < 0.5 ? '就在附近' : x.distance + 'km' }}</template></div>
          </div>
        </div>
      </template>
      <div class="section-title">近期赛事<span class="more" @click="$router.push('/event')">全部</span></div>
      <div class="hscroll">
        <div v-for="e in data.events" :key="e.id" class="ev" @click="$router.push('/event/' + e.id)">
          <img :src="e.cover" /><div class="evb"><div class="ellipsis t">{{ e.name }}</div><div class="footnote">{{ friendlyTime(e.startTime) }} · {{ e.baseName }}</div></div>
        </div>
      </div>
      <div class="section-title">推荐基地<span class="more" @click="$router.push('/bases')">更多</span></div>
      <div class="card">
        <div v-for="b in data.bases" :key="b.id" class="base" @click="$router.push('/base/' + b.id)">
          <img :src="b.cover" class="bimg" />
          <div class="bmain">
            <div class="t ellipsis">{{ b.name }}</div>
            <div class="caption ellipsis">{{ b.address }}</div>
            <div class="footnote">{{ b.businessHours }} · {{ b.tableCount }}张牌桌<span v-if="b.distance != null"> · {{ b.distance }}km</span></div>
          </div>
          <van-icon name="arrow" color="var(--ios-text-3)" />
        </div>
      </div>
      <p class="footnote notice">{{ data.notice }}</p>
    </van-pull-refresh>
    <TabBar />
  </div>
</template>
<script setup>
defineOptions({ name: 'Home' })
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { get } from '@/api/request'
import { friendlyTime, getLocation } from '@/utils'
import { useUserStore } from '@/store/user'
import TabBar from '@/components/TabBar.vue'
const router = useRouter()
const user = useUserStore()
const data = ref({ banners: [], bases: [], events: [] })
const refreshing = ref(false)
const today = computed(() => dayjs().format('M月D日') + ' ' + ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六'][dayjs().day()])
const quicks = [
  { t: '约搭子', i: 'friends', c: 'linear-gradient(135deg,#ff6b5e,#ff3b30)', to: '/match' },
  { t: '掼蛋陪打', i: 'service-o', c: 'linear-gradient(135deg,#a78bfa,#5856d6)', to: '/coach' },
  { t: '排行榜', i: 'bar-chart-o', c: 'linear-gradient(135deg,#ffd60a,#ff9500)', to: '/ranking' },
  { t: '会员开通', i: 'vip-card-o', c: 'linear-gradient(135deg,#d4a35a,#a8742f)', to: '/mine/member' },
  { t: '周边商家', i: 'shop-o', c: 'linear-gradient(135deg,#5ac8fa,#007aff)', to: '/mall' },
  { t: '掼蛋学堂', i: 'notes-o', c: 'linear-gradient(135deg,#7ee08a,#28a745)', to: '/school' },
  { t: '拼团开卡', i: 'fire-o', c: 'linear-gradient(135deg,#ff6b8a,#ff2d55)', to: '/activity' },
  { t: '签到领豆', i: 'gold-coin-o', c: 'linear-gradient(135deg,#ffb340,#ff9500)', to: '/mine/tasks' },
  { t: '记分本', i: 'records-o', c: 'linear-gradient(135deg,#d08cff,#af52de)', to: '/score' },
  { t: '供应商城', i: 'bag-o', c: 'linear-gradient(135deg,#ff453a,#c8102e)', to: '/shop' }
]
const v25Links = [
  { t: '附近发现', i: 'aim', c: '#ff3b30', to: '/nearby' },
  { t: '俱乐部/门店', i: 'cluster-o', c: '#007aff', to: '/orgs' },
  { t: '名师裁判', i: 'certificate', c: '#ff9500', to: '/instructors' },
  { t: '集赞领券', i: 'good-job-o', c: '#34c759', to: '/activity/likes' }
]
const go = to => router.push(to)
function openBanner(b) {
  if (b.linkType === 1) router.push('/event/' + b.linkValue)
  else if (b.linkType === 2) router.push('/course/' + b.linkValue)
  else if (b.linkType === 3) router.push('/base/' + b.linkValue)
  else if (b.linkType === 4 && b.linkValue) location.href = b.linkValue
  else router.push('/mine/invite')
}
async function load() {
  const loc = await getLocation()
  const r = await get('/app/home', loc || {})
  data.value = r.data
  refreshing.value = false
  user.load()
}
onMounted(load)
</script>
<style scoped>
.brand-row { display: flex; align-items: center; gap: 9px; margin-top: 2px; }
.brand-logo { width: 32px; height: 32px; border-radius: 9px; object-fit: cover; box-shadow: 0 3px 10px rgba(200, 16, 46, .28); }
.banner { margin: 4px 16px 0; border-radius: 16px; overflow: hidden; aspect-ratio: 750 / 320; }
.banner-img { width: 100%; height: 100%; object-fit: cover; display: block; }
.quick { display: grid; grid-template-columns: repeat(5, 1fr); row-gap: 14px; padding: 18px 8px 10px; }
.q { display: flex; flex-direction: column; align-items: center; gap: 6px; font-size: 13px; }
.qi { width: 48px; height: 48px; border-radius: 14px; color: #fff; font-size: 24px; display: flex; align-items: center; justify-content: center; box-shadow: 0 6px 14px rgba(0,0,0,.12); }
.v30-bar { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; padding: 0 16px 12px; }
.v30-card { border-radius: 12px; padding: 9px 10px; color: #fff; display: flex; flex-direction: column; gap: 2px; box-shadow: 0 4px 12px rgba(15,23,42,.1); cursor: pointer; }
.v30-card.intro { background: linear-gradient(135deg, #b91c1c, #7f1d1d); }
.v30-card.kb { background: linear-gradient(135deg, #d97706, #b45309); }
.v30-card.ai { background: linear-gradient(135deg, #4f46e5, #2563eb); }
.v30-t { display: flex; align-items: center; gap: 4px; font-size: 13px; font-weight: 800; }
.v30-card small { font-size: 10px; opacity: .9; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.v25-strip { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; padding: 2px 16px 8px; }
.vs-pill { background: var(--ios-card); border-radius: 11px; padding: 8px 4px; display: flex; align-items: center; justify-content: center; gap: 4px; font-size: 12px; font-weight: 600; box-shadow: 0 1px 4px rgba(0,0,0,.04); }
.live { display: flex; align-items: center; font-size: 14px; margin-top: 6px; }
.live .dot { width: 8px; height: 8px; border-radius: 50%; background: var(--ios-green); margin-right: 8px; box-shadow: 0 0 0 4px rgba(52,199,89,.2); }
.live b { color: var(--ios-red); }
.live .ml { margin-left: auto; color: var(--ios-text-3); }
.hscroll { display: flex; gap: 12px; overflow-x: auto; padding: 0 16px 4px; scrollbar-width: none; }
.hscroll::-webkit-scrollbar { display: none; }
.nb { flex: 0 0 58%; background: var(--ios-card); border-radius: 14px; padding: 12px 14px; min-width: 0; }
.nb .nt { display: flex; align-items: baseline; gap: 6px; margin-bottom: 4px; } .nb .nt b { font-size: 20px; }
.nb .left { margin-left: auto; font-size: 12px; color: var(--ios-red); background: rgba(255,59,48,.1); border-radius: 6px; padding: 1px 6px; }
.nb .t { font-weight: 600; margin-bottom: 2px; }
.ev { flex: 0 0 72%; background: var(--ios-card); border-radius: 14px; overflow: hidden; }
.ev img { width: 100%; aspect-ratio: 3 / 2; object-fit: cover; display: block; max-height: 150px; }
.evb { padding: 10px 12px; } .evb .t { font-weight: 600; margin-bottom: 2px; }
.base { display: flex; align-items: center; gap: 12px; padding: 12px 16px; position: relative; }
.base + .base::before { content: ''; position: absolute; top: 0; left: 92px; right: 0; border-top: .5px solid var(--ios-sep); }
.bimg { width: 64px; height: 64px; border-radius: 12px; object-fit: cover; flex-shrink: 0; }
.bmain { flex: 1; min-width: 0; } .bmain .t { font-weight: 600; margin-bottom: 2px; }
.notice { text-align: center; padding: 6px 24px 10px; }
</style>
