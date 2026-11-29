<template>
  <div class="ios-page">
    <header class="ios-navbar">
      <div>
        <div class="ios-large-title">智弈掼蛋</div>
        <div class="sub-caption">纯绿色智力竞技 · 官方基地联盟</div>
      </div>
      <div class="nav-actions">
        <button class="theme-chip" @click="cycleTheme">{{ themeLabel }}</button>
      </div>
    </header>

    <!-- 下拉刷新 + 上滑触底自动加载下一页（严禁分页组件） -->
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <div class="page-pad">
        <!-- 官方赛事 / 认证课程 轮播图 -->
        <van-swipe class="hero-swipe" :autoplay="4000" indicator-color="#ffffff">
          <van-swipe-item v-for="b in banners" :key="b.id" @click="onBannerClick(b)">
            <div class="banner-wrap">
              <img :src="b.imageUrl" :alt="b.title" class="banner-img" />
            </div>
          </van-swipe-item>
        </van-swipe>

        <!-- 4大快捷入口：约搭子、排行榜、会员开通、基地入驻 -->
        <div class="quick-grid">
          <div class="quick-item" @click="router.push('/matches')">
            <div class="quick-icon q-blue"><van-icon name="friends" size="22" /></div>
            <span>约搭子</span>
          </div>
          <div class="quick-item" @click="router.push('/events?tab=rank')">
            <div class="quick-icon q-gold"><van-icon name="award" size="22" /></div>
            <span>排行榜</span>
          </div>
          <div class="quick-item" @click="router.push('/member')">
            <div class="quick-icon q-dark"><van-icon name="vip-card" size="22" /></div>
            <span>会员开通</span>
          </div>
          <div class="quick-item" @click="router.push('/base-apply')">
            <div class="quick-icon q-green"><van-icon name="shop" size="22" /></div>
            <span>基地入驻</span>
          </div>
        </div>

        <!-- 合规公告胶囊 -->
        <div class="compliance-bar">
          <van-icon name="shield-o" color="var(--ios-green)" size="16" />
          <span>倡导健康绿色智力运动 · 严禁任何涉赌与现金交易 · 竞技积分段位认证</span>
        </div>

        <div class="ios-section-title">
          <span>推荐合作基地</span>
          <span class="ios-pill blue">共 {{ total }} 家官方馆</span>
        </div>

        <van-list
          v-model:loading="loading"
          :finished="finished"
          finished-text="— 已展示全部官方合作基地 —"
          @load="loadNextPage"
        >
          <div class="base-list">
            <div v-for="base in bases" :key="base.id" class="ios-card base-card" @click="openBaseDetail(base)">
              <div class="base-cover-wrap">
                <img :src="base.coverUrl || '/images/base-1.svg'" class="base-cover" />
                <span class="rating-badge">★ {{ base.rating || '4.9' }}</span>
                <span v-if="base.myRemainingTimes > 0" class="quota-badge">
                  剩 {{ base.myRemainingTimes }} 次免费
                </span>
              </div>
              <div class="base-body">
                <div class="base-title-row">
                  <b class="base-name">{{ base.baseName }}</b>
                  <span class="ios-pill gray">{{ base.city }}</span>
                </div>
                <div class="base-addr">
                  <van-icon name="location-o" /> {{ base.address }}
                </div>
                <div class="base-meta-row">
                  <span>{{ base.tableCount }} 张标准赛桌 · {{ base.openHours }}</span>
                  <span class="go-match-link">去约局 ›</span>
                </div>
              </div>
            </div>
          </div>
        </van-list>
      </div>
    </van-pull-refresh>

    <!-- 基地详情底部 Apple Sheet -->
    <van-popup v-model:show="detailShow" position="bottom" round :style="{ padding: '18px 16px 26px' }">
      <div v-if="activeBase" class="base-sheet">
        <div class="sheet-handle"></div>
        <img :src="activeBase.coverUrl || '/images/base-1.svg'" class="sheet-img" />
        <div class="sheet-title">{{ activeBase.baseName }}</div>
        <div class="sheet-sub">{{ activeBase.city }} · {{ activeBase.address }}</div>
        <div class="sheet-tags">
          <span class="ios-pill blue">{{ activeBase.tableCount }} 桌竞技场地</span>
          <span class="ios-pill green">营业 {{ activeBase.openHours }}</span>
          <span class="ios-pill gold">我的剩余免费次数: {{ activeBase.myRemainingTimes || 0 }} 次</span>
        </div>
        <p class="sheet-intro">{{ activeBase.intro || '官方认证绿色智力竞技基地，欢迎以牌会友。' }}</p>
        <div class="sheet-coord">
          <span>联系人：{{ activeBase.contactName }} ({{ activeBase.contactPhone }})</span>
          <span>坐标：{{ activeBase.longitude }}, {{ activeBase.latitude }}</span>
        </div>
        <button class="ios-btn-primary" @click="goMatchAtBase(activeBase)">在此基地发起约搭子</button>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/utils/request'
import { useH5ThemeStore } from '@/stores/theme'

const router = useRouter()
const theme = useH5ThemeStore()

const banners = ref<any[]>([])
const bases = ref<any[]>([])
const total = ref(0)
const pageNum = ref(1)
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)

const detailShow = ref(false)
const activeBase = ref<any>(null)

const themeLabel = computed(() => theme.mode === 'light' ? '☀️ 浅色' : (theme.mode === 'dark' ? '🌙 深色' : '⚙️ 自动'))

function cycleTheme() {
  const next = theme.mode === 'light' ? 'dark' : (theme.mode === 'dark' ? 'system' : 'light')
  theme.setMode(next)
}

async function loadHome() {
  const res: any = await request.get('/h5/home')
  banners.value = res.data?.banners || []
}

async function loadNextPage() {
  try {
    const res: any = await request.get('/h5/bases', { params: { pageNum: pageNum.value, pageSize: 6 } })
    const list = res.data?.records || []
    total.value = res.data?.total || 0
    if (pageNum.value === 1) bases.value = list
    else bases.value.push(...list)
    pageNum.value++
    if (bases.value.length >= total.value || list.length === 0) {
      finished.value = true
    }
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

function onRefresh() {
  pageNum.value = 1
  finished.value = false
  loading.value = true
  loadHome()
  loadNextPage()
}

function onBannerClick(b: any) {
  if (b.targetType === 'TOURNAMENT') router.push('/events?tab=tournament')
  else if (b.targetType === 'COURSE') router.push('/events?tab=course')
  else if (b.targetType === 'MEMBER') router.push('/member')
  else router.push('/base-apply')
}

function openBaseDetail(b: any) {
  activeBase.value = b
  detailShow.value = true
}

function goMatchAtBase(b: any) {
  detailShow.value = false
  router.push(`/matches?baseId=${b.id}`)
}

onMounted(() => {
  loadHome()
})
</script>

<style scoped>
.sub-caption { font-size: 11px; color: var(--ios-muted); margin-top: 1px; }
.theme-chip {
  border: 0.5px solid var(--ios-separator);
  background: var(--ios-card-2);
  color: var(--ios-label);
  border-radius: 999px;
  padding: 5px 11px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}
.hero-swipe { border-radius: 20px; overflow: hidden; box-shadow: var(--ios-shadow); }
.banner-wrap { width: 100%; aspect-ratio: 2 / 1; }
.banner-img { width: 100%; height: 100%; object-fit: cover; display: block; }

.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
  margin-top: 14px;
}
.quick-item {
  background: var(--ios-card);
  border-radius: 16px;
  padding: 12px 6px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 7px;
  font-size: 12px;
  font-weight: 600;
  box-shadow: var(--ios-shadow);
  border: 0.5px solid var(--ios-separator);
  cursor: pointer;
}
.quick-icon {
  width: 42px;
  height: 42px;
  border-radius: 13px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
}
.q-blue { background: linear-gradient(135deg, #007aff, #5ac8fa); }
.q-gold { background: linear-gradient(135deg, #f59e0b, #d97706); }
.q-dark { background: linear-gradient(135deg, #1f2937, #b45309); }
.q-green { background: linear-gradient(135deg, #10b981, #059669); }

.compliance-bar {
  margin-top: 12px;
  padding: 8px 12px;
  border-radius: 12px;
  background: var(--ios-card);
  border: 0.5px solid var(--ios-separator);
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 11.5px;
  color: var(--ios-secondary);
}

.base-list { display: flex; flex-direction: column; gap: 12px; }
.base-card { padding: 0; overflow: hidden; cursor: pointer; }
.base-cover-wrap { position: relative; width: 100%; height: 136px; }
.base-cover { width: 100%; height: 100%; object-fit: cover; display: block; }
.rating-badge {
  position: absolute; top: 10px; left: 10px;
  background: rgba(0, 0, 0, 0.55); backdrop-filter: blur(8px);
  color: #fde68a; font-size: 11.5px; font-weight: 700;
  padding: 3px 9px; border-radius: 999px;
}
.quota-badge {
  position: absolute; top: 10px; right: 10px;
  background: rgba(52, 199, 89, 0.92); color: #fff;
  font-size: 11px; font-weight: 700; padding: 3px 9px; border-radius: 999px;
}
.base-body { padding: 12px 14px; }
.base-title-row { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.base-name { font-size: 15px; }
.base-addr { font-size: 12px; color: var(--ios-secondary); margin: 5px 0 8px; }
.base-meta-row { display: flex; justify-content: space-between; align-items: center; font-size: 12px; color: var(--ios-muted); }
.go-match-link { color: var(--ios-blue); font-weight: 600; }

.sheet-handle { width: 38px; height: 4px; border-radius: 999px; background: var(--ios-separator); margin: 0 auto 12px; }
.sheet-img { width: 100%; height: 155px; object-fit: cover; border-radius: 14px; }
.sheet-title { font-size: 18px; font-weight: 800; margin-top: 12px; }
.sheet-sub { font-size: 12.5px; color: var(--ios-secondary); margin-top: 4px; }
.sheet-tags { display: flex; flex-wrap: wrap; gap: 6px; margin: 10px 0; }
.sheet-intro { font-size: 13px; line-height: 1.6; color: var(--ios-secondary); margin-bottom: 10px; }
.sheet-coord { display: flex; flex-direction: column; gap: 3px; font-size: 12px; color: var(--ios-muted); margin-bottom: 14px; }
</style>
