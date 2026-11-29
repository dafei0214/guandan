<template>
  <div class="ios-page">
    <header class="ios-navbar">
      <div class="ios-large-title">约搭子</div>
      <button class="create-pill" @click="openCreate">+ 发起约局</button>
    </header>

    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <div class="page-pad">
        <!-- 大厅 / 我的约局 分段控制 -->
        <div class="ios-segmented" style="grid-template-columns: 1fr 1fr; margin-bottom: 10px">
          <button class="ios-seg-btn" :class="{ active: !mineOnly }" @click="switchScope(false)">约局大厅</button>
          <button class="ios-seg-btn" :class="{ active: mineOnly }" @click="switchScope(true)">我的约局</button>
        </div>

        <!-- 按时间、地点(基地)筛选 -->
        <div class="filter-chips">
          <button v-for="d in dateOpts" :key="d.value" class="chip" :class="{ active: dateScope === d.value }" @click="selectDate(d.value)">
            {{ d.label }}
          </button>
          <button class="chip" :class="{ active: Boolean(selectedBaseId) }" @click="basePickerShow = true">
            {{ selectedBaseName || '全部合作基地 ▾' }}
          </button>
        </div>

        <van-list
          v-model:loading="loading"
          :finished="finished"
          finished-text="— 已加载全部约局 —"
          @load="loadNextPage"
        >
          <div class="match-list">
            <div v-for="m in matches" :key="m.id" class="ios-card match-card" @click="openDetail(m.id)">
              <div class="m-top">
                <b class="m-title">{{ m.title }}</b>
                <span class="ios-pill" :class="m.status === 1 ? 'green' : (m.status === 0 ? 'blue' : 'gray')">
                  {{ m.status === 1 ? '已满员' : (m.status === 0 ? `招募中 ${m.currentPlayers}/${m.maxPlayers}` : '已结束') }}
                </span>
              </div>
              <div class="m-info">
                <div><van-icon name="clock-o" /> {{ fmtTime(m.matchTime) }}</div>
                <div><van-icon name="location-o" /> {{ m.baseName }}</div>
              </div>
              <div class="m-foot">
                <div class="avatar-stack">
                  <span v-for="p in (m.participants || []).slice(0, 4)" :key="p.id" class="mini-av">
                    {{ (p.userNickname || '友').slice(0, 1) }}
                  </span>
                  <span class="creator-txt">发起人: {{ m.creatorName }}</span>
                </div>
                <span v-if="m.notifySent === 1" class="ios-pill green">🔔 已发满员通知</span>
                <span v-else class="join-hint">{{ m.joined ? '已报名 ›' : '点击报名 ›' }}</span>
              </div>
            </div>
          </div>
        </van-list>
      </div>
    </van-pull-refresh>

    <!-- 基地筛选底部弹窗 -->
    <van-popup v-model:show="basePickerShow" position="bottom" round :style="{ padding: '16px' }">
      <div class="sheet-title" style="margin-bottom: 10px">按合作基地筛选</div>
      <div class="base-pick-list">
        <div class="pick-row" @click="pickBase(null, '')">全部合作基地</div>
        <div v-for="b in baseOptions" :key="b.id" class="pick-row" @click="pickBase(b.id, b.baseName)">
          <span>{{ b.baseName }}</span>
          <span style="font-size: 12px; color: var(--ios-muted)">{{ b.city }}</span>
        </div>
      </div>
    </van-popup>

    <!-- 发起约局底部弹窗 -->
    <van-popup v-model:show="createShow" position="bottom" round :style="{ padding: '18px 16px 26px', maxHeight: '85vh', overflowY: 'auto' }">
      <div class="sheet-title" style="margin-bottom: 12px">发起绿色切磋约局</div>
      <van-cell-group inset>
        <van-field v-model="cForm.title" label="约局主题" placeholder="例如：周五晚夫子庙4人切磋局" />
        <van-field label="合作基地" :model-value="cBaseLabel" readonly is-link placeholder="选择官方基地" @click="cBasePick = true" />
        <van-field v-model="cForm.matchTimeStr" label="开局时间" type="datetime-local" />
        <van-field label="约局人数">
          <template #input>
            <van-radio-group v-model="cForm.maxPlayers" direction="horizontal">
              <van-radio :name="4">4人(1桌)</van-radio>
              <van-radio :name="8">8人(2桌)</van-radio>
              <van-radio :name="12">12人(3桌)</van-radio>
            </van-radio-group>
          </template>
        </van-field>
        <van-field v-model="cForm.remark" label="约局说明" type="textarea" rows="2" placeholder="纯绿色智力切磋，文明约牌" />
      </van-cell-group>
      <div class="wx-sub-tip">🔔 人满后将通过「微信订阅消息」自动通知发起人与全体报名牌友</div>
      <button class="ios-btn-primary" style="margin-top: 12px" @click="submitCreate">发布约局并生成微信分享</button>
    </van-popup>

    <van-popup v-model:show="cBasePick" position="bottom" round :style="{ padding: '16px' }">
      <div class="base-pick-list">
        <div v-for="b in baseOptions" :key="b.id" class="pick-row" @click="cForm.baseId = b.id; cBaseLabel = b.baseName; cBasePick = false">
          <span>{{ b.baseName }}</span>
          <span style="font-size: 12px; color: var(--ios-muted)">{{ b.city }}</span>
        </div>
      </div>
    </van-popup>

    <!-- 约局详情 / 报名 / 分享 / 满员订阅消息通知 -->
    <van-popup v-model:show="detailShow" position="bottom" round :style="{ padding: '18px 16px 26px', maxHeight: '86vh', overflowY: 'auto' }">
      <div v-if="activeMatch">
        <div style="display: flex; justify-content: space-between; align-items: center; gap: 8px">
          <div class="sheet-title">{{ activeMatch.title }}</div>
          <span class="ios-pill" :class="activeMatch.status === 1 ? 'green' : 'blue'">
            {{ activeMatch.currentPlayers }}/{{ activeMatch.maxPlayers }}人
          </span>
        </div>
        <div class="detail-meta">
          <div>📍 合作基地：{{ activeMatch.baseName }}</div>
          <div>🕒 开局时间：{{ fmtTime(activeMatch.matchTime) }}</div>
          <div>🏅 建议段位：{{ activeMatch.minDanLevel }} 段及以上 · 发起人：{{ activeMatch.creatorName }}</div>
          <div v-if="activeMatch.remark">📝 说明：{{ activeMatch.remark }}</div>
        </div>

        <div v-if="activeMatch.notifySent === 1" class="full-notify-banner">
          <b>🔔 微信满员订阅消息已送达</b>
          <p>{{ activeMatch.notifyLog }}</p>
        </div>

        <div class="ios-section-title" style="font-size: 14px">已报名牌友 ({{ (activeMatch.participants || []).length }})</div>
        <div class="roster-grid">
          <div v-for="p in activeMatch.participants || []" :key="p.id" class="roster-item">
            <span class="mini-av lg">{{ (p.userNickname || '友').slice(0, 1) }}</span>
            <div>
              <div style="font-weight: 600; font-size: 13px">{{ p.userNickname }}</div>
              <div style="font-size: 11px; color: var(--ios-muted)">{{ p.userDanName }}</div>
            </div>
          </div>
        </div>

        <div style="display: flex; align-items: center; justify-content: space-between; margin: 12px 0; font-size: 12.5px">
          <span>授权接收微信「人满成局」订阅消息</span>
          <van-switch v-model="subscribeNotify" size="20px" />
        </div>

        <div class="detail-btn-row">
          <button class="share-btn" @click="shareWechat(activeMatch)">分享给微信好友</button>
          <button
            v-if="!activeMatch.joined && activeMatch.status === 0"
            class="ios-btn-primary"
            @click="joinMatch(activeMatch.id)"
          >立即报名加入</button>
          <button
            v-else-if="activeMatch.joined && activeMatch.status !== 2"
            class="quit-btn"
            @click="quitMatch(activeMatch.id)"
          >取消报名</button>
          <button v-else class="ios-btn-primary" disabled>本局已满员</button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showSuccessToast, showToast } from 'vant'
import request from '@/utils/request'
import { useH5AuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useH5AuthStore()

const matches = ref<any[]>([])
const baseOptions = ref<any[]>([])
const total = ref(0)
const pageNum = ref(1)
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)

const mineOnly = ref(false)
const dateScope = ref('')
const selectedBaseId = ref<number | null>(route.query.baseId ? Number(route.query.baseId) : null)
const selectedBaseName = ref('')
const basePickerShow = ref(false)

const createShow = ref(false)
const cBasePick = ref(false)
const cBaseLabel = ref('')
const cForm = reactive({
  title: '',
  baseId: null as number | null,
  matchTimeStr: new Date(Date.now() + 3 * 3600 * 1000).toISOString().slice(0, 16),
  maxPlayers: 4,
  minDanLevel: 1,
  remark: '纯绿色智力切磋，以牌会友，准时赴约！'
})

const detailShow = ref(false)
const activeMatch = ref<any>(null)
const subscribeNotify = ref(true)

const dateOpts = [
  { label: '全部时间', value: '' },
  { label: '今天', value: 'today' },
  { label: '明天', value: 'tomorrow' },
  { label: '近7天', value: 'week' }
]

function fmtTime(v: any) {
  return typeof v === 'string' ? v.replace('T', ' ').slice(0, 16) : '-'
}

async function loadNextPage() {
  try {
    const params: any = { pageNum: pageNum.value, pageSize: 8 }
    if (dateScope.value) params.dateScope = dateScope.value
    if (selectedBaseId.value) params.baseId = selectedBaseId.value
    if (mineOnly.value) params.mineOnly = true
    const res: any = await request.get('/h5/matches', { params })
    const list = res.data?.records || []
    total.value = res.data?.total || 0
    if (pageNum.value === 1) matches.value = list
    else matches.value.push(...list)
    pageNum.value++
    if (matches.value.length >= total.value || list.length === 0) finished.value = true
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

function switchScope(mine: boolean) {
  if (mine && !auth.loggedIn) {
    showToast('请先登录查看我的约局')
    router.push('/login')
    return
  }
  mineOnly.value = mine
  onRefresh()
}

function selectDate(v: string) {
  dateScope.value = v
  onRefresh()
}

function pickBase(id: number | null, name: string) {
  selectedBaseId.value = id
  selectedBaseName.value = name
  basePickerShow.value = false
  onRefresh()
}

function openCreate() {
  if (!auth.loggedIn) {
    showToast('请先登录后发起约局')
    router.push('/login')
    return
  }
  if (!cForm.baseId && baseOptions.value.length > 0) {
    cForm.baseId = baseOptions.value[0].id
    cBaseLabel.value = baseOptions.value[0].baseName
  }
  createShow.value = true
}

async function submitCreate() {
  if (!cForm.title || !cForm.baseId) {
    showToast('请填写约局主题并选择合作基地')
    return
  }
  const res: any = await request.post('/biz/matches', {
    title: cForm.title,
    baseId: cForm.baseId,
    matchTime: cForm.matchTimeStr.length === 16 ? cForm.matchTimeStr + ':00' : cForm.matchTimeStr,
    maxPlayers: cForm.maxPlayers,
    minDanLevel: cForm.minDanLevel,
    remark: cForm.remark
  })
  showSuccessToast(res.message || '约局发布成功')
  createShow.value = false
  cForm.title = ''
  onRefresh()
}

async function openDetail(id: number) {
  const res: any = await request.get(`/biz/matches/${id}`)
  activeMatch.value = res.data
  detailShow.value = true
}

async function joinMatch(id: number) {
  if (!auth.loggedIn) {
    showToast('请先登录后报名约局')
    router.push('/login')
    return
  }
  const res: any = await request.post(`/biz/matches/${id}/join`, { subscribeNotify: subscribeNotify.value })
  activeMatch.value = res.data
  showSuccessToast(res.message || '报名成功')
  onRefresh()
}

async function quitMatch(id: number) {
  await request.post(`/biz/matches/${id}/quit`)
  showSuccessToast('已取消报名')
  detailShow.value = false
  onRefresh()
}

function shareWechat(m: any) {
  const txt = `【智弈掼蛋约搭子】我在「${m.baseName}」发起了「${m.title}」(${fmtTime(m.matchTime)})，当前${m.currentPlayers}/${m.maxPlayers}人，约局口令：${m.shareCode || m.id}，快来切磋！`
  navigator.clipboard?.writeText(txt).catch(() => {})
  showSuccessToast('已复制微信约局邀请卡片文案，快发给好友吧！')
}

onMounted(async () => {
  const res: any = await request.get('/h5/bases', { params: { pageNum: 1, pageSize: 30 } })
  baseOptions.value = res.data?.records || []
  if (selectedBaseId.value) {
    const found = baseOptions.value.find((b) => b.id === selectedBaseId.value)
    if (found) selectedBaseName.value = found.baseName
  }
})
</script>

<style scoped>
.create-pill {
  border: none; background: var(--ios-blue); color: #fff;
  padding: 6px 14px; border-radius: 999px; font-size: 12.5px; font-weight: 700; cursor: pointer;
}
.filter-chips { display: flex; gap: 7px; overflow-x: auto; padding-bottom: 8px; }
.filter-chips::-webkit-scrollbar { display: none; }
.chip {
  flex-shrink: 0; border: 0.5px solid var(--ios-separator);
  background: var(--ios-card); color: var(--ios-secondary);
  padding: 5px 12px; border-radius: 999px; font-size: 12px; font-weight: 600; cursor: pointer;
}
.chip.active { background: var(--ios-blue); color: #fff; border-color: var(--ios-blue); }

.match-list { display: flex; flex-direction: column; gap: 10px; }
.match-card { cursor: pointer; }
.m-top { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
.m-title { font-size: 15px; flex: 1; min-width: 0; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.m-info { margin: 8px 0; display: flex; flex-direction: column; gap: 4px; font-size: 12.5px; color: var(--ios-secondary); }
.m-foot { display: flex; justify-content: space-between; align-items: center; padding-top: 8px; border-top: 0.5px solid var(--ios-separator); }
.avatar-stack { display: flex; align-items: center; gap: 4px; }
.mini-av {
  width: 24px; height: 24px; border-radius: 50%;
  background: linear-gradient(135deg, #007aff, #34c759); color: #fff;
  display: inline-flex; align-items: center; justify-content: center; font-size: 11px; font-weight: 700;
}
.mini-av.lg { width: 32px; height: 32px; font-size: 13px; }
.creator-txt { font-size: 11.5px; color: var(--ios-muted); margin-left: 4px; }
.join-hint { font-size: 12px; color: var(--ios-blue); font-weight: 600; }

.sheet-title { font-size: 17px; font-weight: 800; }
.base-pick-list { max-height: 55vh; overflow-y: auto; }
.pick-row {
  padding: 12px 6px; border-bottom: 0.5px solid var(--ios-separator);
  display: flex; justify-content: space-between; font-size: 14px; cursor: pointer;
}
.wx-sub-tip {
  margin-top: 10px; padding: 8px 12px; border-radius: 10px;
  background: rgba(52, 199, 89, 0.12); color: var(--ios-green); font-size: 12px;
}
.detail-meta {
  margin: 10px 0; padding: 10px 12px; border-radius: 14px;
  background: var(--ios-card-2); display: flex; flex-direction: column; gap: 5px;
  font-size: 12.5px; color: var(--ios-secondary);
}
.full-notify-banner {
  padding: 10px 12px; border-radius: 12px; margin-bottom: 10px;
  background: rgba(52, 199, 89, 0.14); color: var(--ios-green); font-size: 12px; line-height: 1.5;
}
.roster-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 8px; }
.roster-item {
  display: flex; align-items: center; gap: 8px; padding: 8px;
  border-radius: 12px; background: var(--ios-card-2);
}
.detail-btn-row { display: grid; grid-template-columns: 1fr 1.2fr; gap: 10px; margin-top: 10px; }
.share-btn {
  border: 1px solid var(--ios-blue); background: transparent; color: var(--ios-blue);
  border-radius: 13px; padding: 12px; font-size: 14px; font-weight: 600; cursor: pointer;
}
.quit-btn {
  border: none; background: rgba(255, 59, 48, 0.14); color: var(--ios-red);
  border-radius: 13px; padding: 12px; font-size: 14px; font-weight: 600; cursor: pointer;
}
</style>
