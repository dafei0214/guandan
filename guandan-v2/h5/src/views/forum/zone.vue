<template>
  <div class="page no-tab">
    <NavBar :title="zone?.name || '论坛专区'">
      <template #right>
        <van-button v-if="zone" size="mini" round type="primary" color="#c81e1e" icon="edit" @click="goPost">发帖</van-button>
      </template>
    </NavBar>

    <template v-if="zone">
      <div class="z-hero">
        <div class="zh-top">
          <div class="zh-ic"><van-icon :name="zone.icon || 'chat-o'" size="24" /></div>
          <div class="zh-info">
            <h2>{{ zone.name }}</h2>
            <div class="zh-stats">{{ zone.memberCount || 0 }} 成员 · {{ zone.postCount || 0 }} 帖子 · {{ zone.postMode === 1 ? '仅版主发帖' : '加入后可发帖' }}</div>
          </div>
          <van-button size="small" round :type="zone.joined ? 'default' : 'warning'" :plain="zone.joined" :loading="joining" @click="toggleJoin">
            {{ zone.joined ? (zone.myRole >= 1 ? '版主 · 已加' : '已加入') : '+ 加入专区' }}
          </van-button>
        </div>
        <p class="zh-intro">{{ zone.intro }}</p>
        <div v-if="zone.notice" class="zh-notice"><van-icon name="volume-o" /> {{ zone.notice }}</div>
        <div v-if="mods.length" class="mods-row">
          <span>专区管理员：</span>
          <span v-for="m in mods" :key="m.id" class="mod-pill" @click="$router.push('/member/' + m.memberId)">
            {{ m.memberName }}<em>({{ m.role === 2 ? '首席' : '版主' }})</em>
          </span>
        </div>
        <div v-if="muted" class="mute-tip">⚠️ 您当前在本专区处于禁言期，暂不可发帖或回复</div>
      </div>

      <div class="segment" style="margin:10px 14px">
        <div :class="{ on: tab === 'recommend' }" @click="tab = 'recommend'; reset()">全部 (置顶优先)</div>
        <div :class="{ on: tab === 'essence' }" @click="tab = 'essence'; reset()">精华帖</div>
        <div :class="{ on: tab === 'latest' }" @click="tab = 'latest'; reset()">最新发布</div>
      </div>

      <van-list v-model:loading="loading" :finished="finished" finished-text="没有更多帖子了" @load="loadPosts">
        <div v-for="p in posts" :key="p.id" class="card card-pad p-card" :class="{ sunk: p.isSunk === 1 }" @click="$router.push('/forum/post/' + p.id)">
          <div class="p-title">
            <span v-if="p.pinLevel === 2" class="b-tag top2">全站置顶</span>
            <span v-else-if="p.pinLevel === 1" class="b-tag top1">置顶</span>
            <span v-if="p.isEssence === 1" class="b-tag ess">精</span>
            <span v-if="p.isSunk === 1" class="b-tag sk">沉底</span>
            <span v-if="p.isLocked === 1" class="b-tag lk">锁</span>
            <span>{{ p.title }}</span>
          </div>
          <div class="p-desc line2">{{ p.content }}</div>
          <div class="p-ft">
            <span>{{ p.authorName }}</span>
            <span>{{ friendlyTime(p.lastReplyTime || p.createTime) }}</span>
            <span style="margin-left:auto"><van-icon name="comment-o" /> {{ p.commentCount || 0 }} · <van-icon name="good-job-o" /> {{ p.likeCount || 0 }}</span>
          </div>
        </div>
        <van-empty v-if="finished && !posts.length" description="该专区暂无帖子，快来发第一帖吧！" />
      </van-list>
    </template>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import { friendlyTime } from '@/utils'
import NavBar from '@/components/NavBar.vue'

const route = useRoute(), router = useRouter()
const zone = ref(null), mods = ref([]), muted = ref(false), joining = ref(false)
const tab = ref('recommend'), posts = ref([]), pageNum = ref(1), loading = ref(false), finished = ref(false)

async function loadZone() {
  const r = await get('/app/forum/zones/' + route.params.id)
  zone.value = r.data?.zone; mods.value = r.data?.moderators || []; muted.value = !!r.data?.muted
}
async function loadPosts() {
  loading.value = true
  try {
    const r = await get('/app/forum/posts', { zoneId: route.params.id, tab: tab.value, pageNum: pageNum.value, pageSize: 15 })
    const rows = r.data?.records || []
    posts.value.push(...rows); pageNum.value++
    if (posts.value.length >= (r.data?.total || 0) || rows.length < 15) finished.value = true
  } finally { loading.value = false }
}
function reset() { posts.value = []; pageNum.value = 1; finished.value = false; loadPosts() }

async function toggleJoin() {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  if (zone.value.joined) {
    await showConfirmDialog({ title: '退出专区', message: `确定退出「${zone.value.name}」吗？` })
  }
  joining.value = true
  try {
    const r = await post(`/app/forum/zones/${zone.value.id}/join`)
    showSuccessToast(r.msg); loadZone()
  } finally { joining.value = false }
}
function goPost() {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  router.push(`/forum/publish?zoneId=${zone.value.id}`)
}

onMounted(loadZone)
</script>

<style scoped>
.z-hero { margin: 10px 14px 4px; border-radius: 16px; padding: 16px; color: #fef3c7; background: linear-gradient(135deg, #991b1b, #5c0f14 70%, #271217); }
.zh-top { display: flex; align-items: center; gap: 10px; }
.zh-ic { width: 44px; height: 44px; border-radius: 12px; background: rgba(255,255,255,.16); display: flex; align-items: center; justify-content: center; flex-shrink: 0; color: #fde68a; }
.zh-info { flex: 1; min-width: 0; }
.zh-info h2 { margin: 0; font-size: 18px; color: #fff; }
.zh-stats { font-size: 11.5px; opacity: .88; margin-top: 2px; }
.zh-intro { margin: 10px 0 6px; font-size: 12.5px; opacity: .94; line-height: 1.5; }
.zh-notice { font-size: 11.5px; background: rgba(0,0,0,.25); padding: 6px 10px; border-radius: 8px; color: #fde68a; line-height: 1.45; }
.mods-row { display: flex; flex-wrap: wrap; align-items: center; gap: 6px; margin-top: 9px; font-size: 11.5px; }
.mod-pill { background: rgba(255,255,255,.16); padding: 2px 8px; border-radius: 99px; color: #fff; cursor: pointer; }
.mod-pill em { font-style: normal; color: #fde68a; font-size: 10px; margin-left: 2px; }
.mute-tip { margin-top: 8px; background: rgba(239,68,68,.3); padding: 5px 10px; border-radius: 8px; font-size: 11.5px; color: #fecaca; }
.p-card { display: flex; flex-direction: column; gap: 6px; }
.p-card.sunk { opacity: .65; }
.p-title { font-size: 15.5px; font-weight: 700; display: flex; flex-wrap: wrap; align-items: center; gap: 5px; }
.b-tag { font-size: 10px; font-weight: 800; padding: 1px 6px; border-radius: 4px; color: #fff; }
.b-tag.top2 { background: #dc2626; } .b-tag.top1 { background: #ea580c; }
.b-tag.ess { background: linear-gradient(135deg, #f59e0b, #b45309); }
.b-tag.sk { background: #64748b; } .b-tag.lk { background: #475569; }
.p-desc { font-size: 13px; color: var(--ios-text-2); line-height: 1.5; }
.line2 { display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.p-ft { display: flex; gap: 10px; font-size: 11.5px; color: var(--ios-text-3); }
</style>
