<template>
  <div class="ios-page">
    <header class="ios-navbar">
      <div class="ios-large-title">赛事与课程</div>
      <span class="ios-pill gold">官方段位认证</span>
    </header>

    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <div class="page-pad">
        <div class="ios-segmented" style="grid-template-columns: repeat(3, 1fr); margin-bottom: 12px">
          <button class="ios-seg-btn" :class="{ active: tab === 'tournament' }" @click="switchTab('tournament')">官方赛事</button>
          <button class="ios-seg-btn" :class="{ active: tab === 'course' }" @click="switchTab('course')">认证课程</button>
          <button class="ios-seg-btn" :class="{ active: tab === 'rank' }" @click="switchTab('rank')">排行榜</button>
        </div>

        <!-- Tab 1: 官方赛事列表 -->
        <van-list
          v-if="tab === 'tournament'"
          v-model:loading="loading"
          :finished="finished"
          finished-text="— 已展示全部官方赛事 —"
          @load="loadNextPage"
        >
          <div class="card-stack">
            <div v-for="t in list" :key="t.id" class="ios-card evt-card" @click="openTourDetail(t.id)">
              <img :src="t.coverUrl || '/images/banner-1.svg'" class="evt-cover" />
              <div class="evt-body">
                <div class="evt-head">
                  <b>{{ t.title }}</b>
                  <span class="ios-pill" :class="t.status === 1 ? 'blue' : (t.status === 2 ? 'orange' : 'gray')">
                    {{ t.status === 1 ? '报名中' : (t.status === 2 ? '进行中' : '已结束') }}
                  </span>
                </div>
                <div class="evt-meta">🏟 {{ t.baseName }} · 🕒 {{ fmtTime(t.startTime) }}</div>
                <div class="evt-foot">
                  <span class="ios-pill gold">🏆 优胜奖 {{ t.rewardPoints }} 竞技积分</span>
                  <span style="font-size: 12px; color: var(--ios-muted)">已报 {{ t.currentParticipants }}/{{ t.maxParticipants }}</span>
                </div>
              </div>
            </div>
          </div>
        </van-list>

        <!-- Tab 2: 官方认证课程列表 -->
        <van-list
          v-else-if="tab === 'course'"
          v-model:loading="loading"
          :finished="finished"
          finished-text="— 已展示全部认证课程 —"
          @load="loadNextPage"
        >
          <div class="card-stack">
            <div v-for="c in list" :key="c.id" class="ios-card evt-card" @click="openCourseDetail(c.id)">
              <img :src="c.coverUrl || '/images/course-1.svg'" class="evt-cover" />
              <div class="evt-body">
                <div class="evt-head">
                  <b>{{ c.title }}</b>
                  <span class="ios-pill green">{{ c.category }}</span>
                </div>
                <div class="evt-meta">👨‍🏫 {{ c.instructor }} · {{ c.lessonHours }} 课时</div>
                <div class="evt-foot">
                  <span style="font-size: 12px; color: var(--ios-secondary)">📍 {{ c.baseName }}</span>
                  <span class="ios-pill blue">{{ c.currentStudents }}/{{ c.maxStudents }} 人</span>
                </div>
              </div>
            </div>
          </div>
        </van-list>

        <!-- Tab 3: 段位排行榜 / 积分排行榜 -->
        <div v-else>
          <div class="ios-segmented" style="grid-template-columns: 1fr 1fr; margin-bottom: 12px">
            <button class="ios-seg-btn" :class="{ active: rankType === 'dan' }" @click="rankType = 'dan'; onRefresh()">段位排行榜</button>
            <button class="ios-seg-btn" :class="{ active: rankType === 'points' }" @click="rankType = 'points'; onRefresh()">积分排行榜</button>
          </div>

          <!-- Top 3 Apple Podium -->
          <div v-if="list.length >= 3" class="podium-grid">
            <div class="ios-card podium silver">
              <div class="crown">🥈</div>
              <b class="p-name">{{ list[1].nickname }}</b>
              <span class="ios-pill blue">{{ list[1].danName }}</span>
              <div class="p-pts">{{ list[1].totalPoints }} 分</div>
            </div>
            <div class="ios-card podium gold">
              <div class="crown">🥇</div>
              <b class="p-name">{{ list[0].nickname }}</b>
              <span class="ios-pill gold">{{ list[0].danName }}</span>
              <div class="p-pts">{{ list[0].totalPoints }} 分</div>
            </div>
            <div class="ios-card podium bronze">
              <div class="crown">🥉</div>
              <b class="p-name">{{ list[2].nickname }}</b>
              <span class="ios-pill green">{{ list[2].danName }}</span>
              <div class="p-pts">{{ list[2].totalPoints }} 分</div>
            </div>
          </div>

          <van-list
            v-model:loading="loading"
            :finished="finished"
            finished-text="— 排行榜加载完毕 —"
            @load="loadNextPage"
          >
            <div class="ios-card rank-table">
              <div v-for="(u, idx) in list" :key="u.id" class="rank-row">
                <span class="rank-no" :class="{ top: idx < 3 }">{{ idx + 1 }}</span>
                <div class="rank-user">
                  <b>{{ u.nickname }}</b>
                  <span style="font-size: 11px; color: var(--ios-muted)">{{ u.danName }}</span>
                </div>
                <b class="rank-score">{{ u.totalPoints }} 积分</b>
              </div>
            </div>
          </van-list>
        </div>
      </div>
    </van-pull-refresh>

    <!-- 赛事详情与报名/积分榜弹窗 -->
    <van-popup v-model:show="tourShow" position="bottom" round :style="{ padding: '18px 16px 26px', maxHeight: '85vh', overflowY: 'auto' }">
      <div v-if="activeTour">
        <img :src="activeTour.coverUrl || '/images/banner-1.svg'" class="evt-cover" style="border-radius: 14px; margin-bottom: 10px" />
        <div class="sheet-title">{{ activeTour.title }}</div>
        <div class="evt-meta" style="margin: 6px 0">🏟 {{ activeTour.baseName }} · 🕒 {{ fmtTime(activeTour.startTime) }}</div>
        <p style="font-size: 13px; color: var(--ios-secondary); line-height: 1.6; margin-bottom: 10px">{{ activeTour.description }}</p>
        <div class="ios-pill gold" style="margin-bottom: 12px">{{ activeTour.danPromotionRule }}</div>

        <div v-if="activeTour.signups?.length" style="margin-bottom: 14px">
          <div style="font-weight: 700; font-size: 13.5px; margin-bottom: 6px">本场赛事积分榜</div>
          <div v-for="(s, i) in activeTour.signups" :key="s.id" class="rank-row">
            <span class="rank-no">{{ i + 1 }}</span>
            <div class="rank-user"><b>{{ s.userNickname }}</b><span style="font-size: 11px; color: var(--ios-muted)">{{ s.userDanName }}</span></div>
            <b style="color: var(--ios-gold)">+{{ s.earnedPoints }} 分</b>
          </div>
        </div>

        <button class="ios-btn-primary" :disabled="activeTour.signedUp || activeTour.status === 3" @click="signupTour(activeTour.id)">
          {{ activeTour.signedUp ? '已报名本场赛事' : (activeTour.status === 3 ? '赛事已结束' : '立即报名参赛') }}
        </button>
      </div>
    </van-popup>

    <!-- 课程详情与报名弹窗 -->
    <van-popup v-model:show="courseShow" position="bottom" round :style="{ padding: '18px 16px 26px' }">
      <div v-if="activeCourse">
        <img :src="activeCourse.coverUrl || '/images/course-1.svg'" class="evt-cover" style="border-radius: 14px; margin-bottom: 10px" />
        <div class="sheet-title">{{ activeCourse.title }}</div>
        <div class="evt-meta" style="margin: 6px 0">👨‍🏫 认证讲师：{{ activeCourse.instructor }} · {{ activeCourse.lessonHours }} 课时</div>
        <div class="evt-meta" style="margin-bottom: 8px">📍 授课基地：{{ activeCourse.baseName }} · {{ fmtTime(activeCourse.scheduleTime) }}</div>
        <p style="font-size: 13px; color: var(--ios-secondary); line-height: 1.6; margin-bottom: 16px">{{ activeCourse.summary }}</p>
        <button class="ios-btn-primary" :disabled="activeCourse.signedUp" @click="signupCourse(activeCourse.id)">
          {{ activeCourse.signedUp ? '已报名本期课程' : '立即报名认证课程' }}
        </button>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showSuccessToast, showToast } from 'vant'
import request from '@/utils/request'
import { useH5AuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useH5AuthStore()

const tab = ref<string>((route.query.tab as string) || 'tournament')
const rankType = ref<'dan' | 'points'>('dan')
const list = ref<any[]>([])
const total = ref(0)
const pageNum = ref(1)
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)

const tourShow = ref(false)
const activeTour = ref<any>(null)
const courseShow = ref(false)
const activeCourse = ref<any>(null)

function fmtTime(v: any) {
  return typeof v === 'string' ? v.replace('T', ' ').slice(0, 16) : '-'
}

async function loadNextPage() {
  try {
    let url = '/h5/tournaments'
    const params: any = { pageNum: pageNum.value, pageSize: 8 }
    if (tab.value === 'course') url = '/h5/courses'
    else if (tab.value === 'rank') { url = '/h5/rankings'; params.type = rankType.value; params.pageSize = 15 }
    const res: any = await request.get(url, { params })
    const rows = res.data?.records || []
    total.value = res.data?.total || 0
    if (pageNum.value === 1) list.value = rows
    else list.value.push(...rows)
    pageNum.value++
    if (list.value.length >= total.value || rows.length === 0) finished.value = true
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

function onRefresh() {
  pageNum.value = 1
  finished.value = false
  loading.value = true
  loadNextPage()
}

function switchTab(t: string) {
  tab.value = t
  list.value = []
  onRefresh()
}

async function openTourDetail(id: number) {
  const res: any = await request.get(`/biz/tournaments/${id}`)
  activeTour.value = res.data
  tourShow.value = true
}

async function signupTour(id: number) {
  if (!auth.loggedIn) { showToast('请先登录报名'); router.push('/login'); return }
  const res: any = await request.post(`/biz/tournaments/${id}/signup`)
  showSuccessToast(res.message || '报名成功')
  openTourDetail(id)
  onRefresh()
}

async function openCourseDetail(id: number) {
  const res: any = await request.get(`/biz/courses/${id}`)
  activeCourse.value = res.data
  courseShow.value = true
}

async function signupCourse(id: number) {
  if (!auth.loggedIn) { showToast('请先登录报名'); router.push('/login'); return }
  const res: any = await request.post(`/biz/courses/${id}/signup`)
  showSuccessToast(res.message || '报名成功')
  openCourseDetail(id)
  onRefresh()
}
</script>

<style scoped>
.card-stack { display: flex; flex-direction: column; gap: 12px; }
.evt-card { padding: 0; overflow: hidden; cursor: pointer; }
.evt-cover { width: 100%; height: 142px; object-fit: cover; display: block; }
.evt-body { padding: 12px 14px; }
.evt-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 8px; font-size: 15px; }
.evt-meta { font-size: 12px; color: var(--ios-secondary); margin: 6px 0; }
.evt-foot { display: flex; justify-content: space-between; align-items: center; margin-top: 8px; }
.sheet-title { font-size: 17px; font-weight: 800; }

.podium-grid { display: grid; grid-template-columns: 1fr 1.12fr 1fr; gap: 8px; margin-bottom: 12px; align-items: end; }
.podium { text-align: center; padding: 12px 6px; display: flex; flex-direction: column; align-items: center; gap: 5px; }
.podium.gold { border: 1px solid rgba(201, 151, 56, 0.55); transform: translateY(-4px); }
.crown { font-size: 22px; }
.p-name { font-size: 13px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 96px; }
.p-pts { font-size: 12px; font-weight: 700; color: var(--ios-gold); }

.rank-table { padding: 6px 14px; }
.rank-row {
  display: flex; align-items: center; gap: 10px;
  padding: 10px 0; border-bottom: 0.5px solid var(--ios-separator);
}
.rank-row:last-child { border-bottom: none; }
.rank-no {
  width: 24px; height: 24px; border-radius: 7px; background: var(--ios-card-2);
  display: inline-flex; align-items: center; justify-content: center; font-size: 12px; font-weight: 700;
}
.rank-no.top { background: rgba(201, 151, 56, 0.2); color: var(--ios-gold); }
.rank-user { flex: 1; display: flex; flex-direction: column; }
.rank-score { font-size: 13.5px; color: var(--ios-blue); }
</style>
