<template>
  <div class="page no-tab">
    <NavBar title="俱乐部主页" />
    <template v-if="org">
      <div class="hero-wrap">
        <img :src="org.cover || '/api/files/seed/base5.png'" class="hero" />
        <div class="hero-mask" />
        <div class="hero-info">
          <div class="chips">
            <span class="chip" :class="org.orgType === 1 ? 'blue' : 'orange'">{{ org.orgType === 1 ? '竞技俱乐部' : '连锁门店' }}</span>
            <span v-if="org.ratingGrade" class="chip grade-pill">{{ org.ratingGrade }} 级认证</span>
            <span class="chip green">官方认证</span>
          </div>
          <h2>{{ org.name }}</h2>
          <div class="sub">{{ org.city }} · {{ org.address }}</div>
        </div>
      </div>

      <div class="card stats">
        <div><b>{{ org.memberCount || 0 }}</b><span>在籍成员</span></div>
        <div><b>{{ bases.length }}</b><span>旗下基地</span></div>
        <div><b>{{ events.length }}</b><span>主办赛事</span></div>
      </div>

      <div v-if="benefits.length" class="card card-pad perks">
        <div class="perk-hd"><van-icon name="gem-o" color="#c81e1e" /> 会员专属权益</div>
        <div class="perk-pills">
          <span v-for="(b, idx) in benefits" :key="idx" class="perk-tag">{{ b }}</span>
        </div>
      </div>

      <van-cell-group inset>
        <van-cell icon="manager-o" title="负责人" :value="org.contact || '官方运营'" />
        <van-cell icon="phone-o" title="联系电话" :value="org.phone" is-link :url="'tel:' + org.phone" />
        <van-cell icon="location-o" title="总部地址" :label="org.address" />
      </van-cell-group>

      <!-- 借鉴截图1：套餐商品（支持空态优雅占位） -->
      <div class="section-title">套餐商品 <span v-if="packages.length" class="sec-sub">{{ packages.length }} 款</span></div>
      <div class="card pkg-card">
        <template v-if="packages.length">
          <div v-for="p in packages" :key="p.id" class="row" @click="$router.push('/goods/' + p.id)">
            <img :src="p.cover || '/api/files/seed/base1.png'" class="thumb" />
            <div class="main">
              <div class="t ellipsis">{{ p.name }}</div>
              <div class="caption ellipsis">{{ p.description || `有效期 ${p.validDays || 30} 天 · 到店核销` }}</div>
              <div class="pkg-price"><b>¥{{ fmtPrice(p.price) }}</b><del v-if="p.originPrice && Number(p.originPrice) > Number(p.price)">¥{{ fmtPrice(p.originPrice) }}</del><span>已售 {{ p.soldCount || 0 }}</span></div>
            </div>
            <span class="pkg-btn">去购买</span>
          </div>
        </template>
        <div v-else class="pkg-empty">暂无套餐商品~</div>
      </div>

      <!-- 借鉴截图1：俱乐部成员三维战绩榜（积分 · 级差分 · 升级数） -->
      <div class="section-title">
        成员战绩榜 ({{ ranking.length }})
        <span v-if="ranking.length > 10" class="sec-sub" style="color:#c81e1e;cursor:pointer" @click="showAllRank = !showAllRank">{{ showAllRank ? '收起前10' : '展开全部 ›' }}</span>
        <span v-else class="sec-sub">积分 · 级差分 · 升级数</span>
      </div>
      <div v-if="ranking.length" class="card card-pad rk-wrap">
        <div v-for="r in displayRanking" :key="r.memberId" class="rk-card" :class="r.rank <= 3 ? 'top' + r.rank : ''" @click="$router.push('/member/' + r.memberId)">
          <span class="rk-no" :class="'no' + r.rank">{{ r.rank === 1 ? '🥇' : r.rank === 2 ? '🥈' : r.rank === 3 ? '🥉' : r.rank }}</span>
          <div class="rk-av" :style="{ background: RANK_COLORS[r.rankLevel || 1] }">
            <img v-if="r.avatar" :src="r.avatar" alt="" />
            <template v-else>{{ (r.nickname || '牌').slice(0, 1) }}</template>
          </div>
          <div class="rk-who">
            <div class="rk-nm ellipsis">{{ r.nickname || '牌友' }}</div>
            <div class="rk-role">{{ r.roleLabel || '队员' }}</div>
          </div>
          <div class="rk-tri">
            <span>积分：<b>{{ r.points }}</b></span>
            <span>级差分：<b>{{ r.netDiff > 0 ? '+' + r.netDiff : r.netDiff }}</b></span>
            <span>升级数：<b>{{ r.upgrades }}</b></span>
          </div>
        </div>
      </div>
      <div v-else class="card pkg-empty">暂无成员战绩数据~</div>

      <div class="section-title">组织简介</div>
      <div class="card card-pad text">{{ org.intro || '致力于推广健康绿色掼蛋智力竞技，欢迎同城牌友加入交流。' }}</div>

      <template v-if="bases.length">
        <div class="section-title">旗下合作基地</div>
        <div class="card">
          <div v-for="b in bases" :key="b.id" class="row" @click="$router.push('/base/' + b.id)">
            <img :src="b.cover" class="thumb" />
            <div class="main">
              <div class="t ellipsis">{{ b.name }}</div>
              <div class="caption ellipsis">{{ b.address }}</div>
              <div class="footnote">{{ b.tableCount }} 张牌桌 · {{ b.businessHours }}</div>
            </div>
            <van-icon name="arrow" color="var(--ios-text-3)" />
          </div>
        </div>
      </template>

      <template v-if="events.length">
        <div class="section-title">主办赛事</div>
        <div class="card">
          <div v-for="ev in events" :key="ev.id" class="row" @click="$router.push('/event/' + ev.id)">
            <img :src="ev.cover" class="thumb" />
            <div class="main">
              <div class="t ellipsis">{{ ev.name }}</div>
              <div class="caption">{{ friendlyTime(ev.startTime) }}</div>
              <div class="footnote">已报 {{ ev.signupCount }}/{{ ev.maxPlayers }} · {{ Number(ev.feeAmount) > 0 ? '¥' + ev.feeAmount : '免费赛' }}</div>
            </div>
            <span class="chip" :class="EVENT_STATUS[ev.status]?.[1]">{{ EVENT_STATUS[ev.status]?.[0] }}</span>
          </div>
        </div>
      </template>

      <div style="height:82px" />
      <div class="bottom-bar">
        <van-button round block :type="org.joined ? 'default' : 'primary'" :plain="org.joined" :loading="busy" @click="toggleJoin">
          {{ org.joined ? '已加入 · 退出俱乐部' : '加入该俱乐部' }}
        </van-button>
      </div>
    </template>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import { EVENT_STATUS, friendlyTime, RANK_COLORS } from '@/utils'
import NavBar from '@/components/NavBar.vue'

const route = useRoute(), router = useRouter()
const org = ref(null), bases = ref([]), events = ref([]), ranking = ref([]), packages = ref([]), busy = ref(false), showAllRank = ref(false)
const displayRanking = computed(() => showAllRank.value ? ranking.value : ranking.value.slice(0, 10))
const fmtPrice = v => { const n = Number(v || 0); return Number.isInteger(n) ? n : n.toFixed(2).replace(/0$/, '') }

const benefits = computed(() => {
  const raw = org.value?.benefitConfig
  if (!raw) return []
  try {
    const parsed = JSON.parse(raw)
    if (Array.isArray(parsed)) return parsed.map(x => typeof x === 'string' ? x : (x.title || x.name || '')).filter(Boolean)
    if (typeof parsed === 'object' && parsed) return Object.entries(parsed).map(([k, v]) => `${k}: ${v}`)
  } catch { /* plain text */ }
  return String(raw).split(/[,，;\n|]/).map(s => s.trim()).filter(Boolean)
})

async function load() {
  const r = await get('/app/v25/orgs/' + route.params.id)
  org.value = r.data.org
  bases.value = r.data.bases || []
  events.value = r.data.events || []
  ranking.value = r.data.ranking || []
  packages.value = r.data.packages || []
}

async function toggleJoin() {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  if (org.value.joined) {
    await showConfirmDialog({ title: '退出俱乐部', message: `确定退出「${org.value.name}」吗？` })
  }
  busy.value = true
  try {
    const r = await post(`/app/v25/orgs/${org.value.id}/join`)
    showSuccessToast(r.msg)
    await load()
  } finally { busy.value = false }
}

onMounted(load)
</script>
<style scoped>
.hero-wrap { position: relative; aspect-ratio: 16 / 9; overflow: hidden; margin-bottom: 12px; }
.hero { width: 100%; height: 100%; object-fit: cover; display: block; }
.hero-mask { position: absolute; inset: 0; background: linear-gradient(to top, rgba(0,0,0,.78) 10%, transparent 65%); }
.hero-info { position: absolute; left: 18px; right: 18px; bottom: 14px; color: #fff; }
.hero-info h2 { margin: 6px 0 2px; font-size: 24px; }
.hero-info .sub { font-size: 13px; opacity: .88; }
.chips { display: flex; gap: 6px; flex-wrap: wrap; }
.grade-pill { background: linear-gradient(135deg, #f59e0b, #b45309) !important; color: #fff !important; font-weight: 700; }
.stats { display: grid; grid-template-columns: repeat(3, 1fr); padding: 14px 0; }
.stats > div { display: flex; flex-direction: column; align-items: center; gap: 2px; }
.stats > div + div { border-left: .5px solid var(--ios-sep); }
.stats b { font-size: 20px; font-variant-numeric: tabular-nums; }
.stats span { font-size: 12px; color: var(--ios-text-2); }
.perks { display: flex; flex-direction: column; gap: 8px; }
.perk-hd { font-size: 13px; font-weight: 600; display: flex; align-items: center; gap: 5px; }
.perk-pills { display: flex; flex-wrap: wrap; gap: 6px; }
.perk-tag { font-size: 11.5px; padding: 3px 10px; border-radius: 99px; background: rgba(200, 30, 30, .08); color: #991b1b; }
.sec-sub { font-size: 12px; font-weight: 400; color: var(--ios-text-3); margin-left: auto; }
.pkg-empty { padding: 26px 16px; text-align: center; font-size: 14px; color: var(--ios-text-3); }
.pkg-price { display: flex; align-items: baseline; gap: 6px; margin-top: 3px; }
.pkg-price b { color: #d93025; font-size: 15px; }
.pkg-price del { color: var(--ios-text-3); font-size: 11px; }
.pkg-price span { color: var(--ios-text-3); font-size: 11px; }
.pkg-btn { flex-shrink: 0; font-size: 12px; font-weight: 600; color: #fff; background: linear-gradient(135deg, #3b82f6, #1d4ed8); padding: 5px 11px; border-radius: 99px; }

/* 借鉴截图1：金/蓝/粉前三突出三维战绩卡片 */
.rk-wrap { display: flex; flex-direction: column; gap: 10px; }
.rk-card {
  display: flex; align-items: center; gap: 10px; padding: 11px 12px; border-radius: 12px;
  border: 1px solid var(--ios-sep); background: var(--ios-card); transition: transform .12s;
}
.rk-card.top1 { background: linear-gradient(90deg, #fff8d6 0%, #fffef7 88%); border-color: #f6dc7a; }
.rk-card.top2 { background: linear-gradient(90deg, #e5f1ff 0%, #f8fbff 88%); border-color: #a8cfff; }
.rk-card.top3 { background: linear-gradient(90deg, #ffece7 0%, #fffaf9 88%); border-color: #ffc2b3; }
:global(html.dark) .rk-card.top1 { background: rgba(245, 197, 24, .14); border-color: rgba(245, 197, 24, .35); }
:global(html.dark) .rk-card.top2 { background: rgba(59, 130, 246, .14); border-color: rgba(59, 130, 246, .35); }
:global(html.dark) .rk-card.top3 { background: rgba(244, 63, 94, .14); border-color: rgba(244, 63, 94, .35); }
.rk-no { width: 20px; text-align: center; font-size: 18px; font-weight: 800; color: var(--ios-text-2); flex-shrink: 0; font-variant-numeric: tabular-nums; }
.rk-no.no1 { color: #eab308; }
.rk-no.no2 { color: #3b82f6; }
.rk-no.no3 { color: #ef4444; }
.rk-av { width: 44px; height: 44px; border-radius: 50%; color: #fff; font-weight: 700; font-size: 17px; display: flex; align-items: center; justify-content: center; overflow: hidden; flex-shrink: 0; box-shadow: 0 2px 6px rgba(0,0,0,.08); }
.rk-av img { width: 100%; height: 100%; object-fit: cover; }
.rk-who { min-width: 68px; flex: 0 1 88px; overflow: hidden; }
.rk-nm { font-size: 15px; font-weight: 700; line-height: 1.25; }
.rk-role { font-size: 11.5px; color: var(--ios-text-2); margin-top: 2px; }
.rk-tri {
  flex: 1; display: flex; flex-wrap: wrap; justify-content: flex-end; align-items: center; gap: 4px 8px;
  font-size: 12px; color: #c43c4b; font-variant-numeric: tabular-nums; text-align: right;
}
.rk-tri b { font-weight: 700; color: #b91c1c; }
.text { line-height: 1.65; white-space: pre-wrap; }
.row { display: flex; align-items: center; gap: 12px; padding: 12px 16px; position: relative; }
.row + .row::before { content: ''; position: absolute; top: 0; left: 84px; right: 0; border-top: .5px solid var(--ios-sep); }
.thumb { width: 56px; height: 56px; border-radius: 10px; object-fit: cover; flex-shrink: 0; }
.main { flex: 1; min-width: 0; }
.main .t { font-weight: 600; margin-bottom: 2px; }
</style>
