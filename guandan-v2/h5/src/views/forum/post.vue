<template>
  <div class="page no-tab post-page">
    <NavBar :title="zone?.name || '帖子详情'">
      <template #right>
        <div style="display:flex;align-items:center;gap:12px">
          <span v-if="canModerate" class="mod-btn" @click="modSheet = true">管理</span>
          <van-icon name="ellipsis" size="20" @click="moreSheet = true" />
        </div>
      </template>
    </NavBar>

    <template v-if="p">
      <div class="card card-pad">
        <div class="author-row">
          <div class="av" :style="{ background: RANK_COLORS[p.authorRank || 1] || '#94a3b8' }" @click="$router.push('/member/' + p.memberId)">
            <img v-if="p.authorAvatar" :src="p.authorAvatar" alt="" />
            <template v-else>{{ (p.authorName || '牌').slice(0, 1) }}</template>
          </div>
          <div class="au-info" @click="$router.push('/member/' + p.memberId)">
            <div class="au-nm">
              <b>{{ p.authorName }}</b>
              <em v-if="p.authorZoneRole === 2" class="r-tag chief">首席版主</em>
              <em v-else-if="p.authorZoneRole === 1" class="r-tag mod">版主</em>
            </div>
            <small>{{ friendlyTime(p.createTime) }} · {{ p.viewCount || 0 }} 阅读</small>
          </div>
          <van-button v-if="!isAuthor" size="mini" round plain type="primary" @click="dmAuthor">私信</van-button>
        </div>

        <h2 class="p-title">
          <span v-if="p.pinLevel === 2" class="b-tag top2">全站置顶</span>
          <span v-else-if="p.pinLevel === 1" class="b-tag top1">置顶</span>
          <span v-if="p.isEssence === 1" class="b-tag ess">精华</span>
          <span v-if="p.isSunk === 1" class="b-tag sk">已沉底</span>
          <span v-if="p.isLocked === 1" class="b-tag lk">已锁评</span>
          {{ p.title }}
        </h2>

        <div class="p-body">{{ p.content }}</div>

        <div v-if="p.tags" class="tag-row">
          <span v-for="tg in p.tags.split(/[,，]/).filter(Boolean)" :key="tg" class="tg"># {{ tg.trim() }}</span>
        </div>

        <!-- 关联卡片（赛事 / 知识库 / 约局 / 俱乐部） -->
        <div v-if="p.refType && p.refId" class="ref-card" @click="openRef">
          <van-icon :name="p.refType === 'kb' ? 'notes-o' : p.refType === 'event' ? 'medal-o' : 'guide-o'" color="#c81e1e" size="18" />
          <span>查看关联{{ ({ kb: '权威知识文档', event: '官方赛事', match: '约局详情', org: '俱乐部主页' })[p.refType] || '内容' }} #{{ p.refId }}</span>
          <van-icon name="arrow" style="margin-left:auto" />
        </div>

        <!-- 互动栏 + 一键联动 AI 助手 -->
        <div class="react-bar">
          <span :class="{ on: p.liked }" @click="toggleLike"><van-icon :name="p.liked ? 'good-job' : 'good-job-o'" /> {{ p.likeCount || 0 }}</span>
          <span :class="{ on: p.faved }" @click="toggleFav"><van-icon :name="p.faved ? 'star' : 'star-o'" /> {{ p.favCount || 0 }}</span>
          <span style="color:#4338ca" @click="$router.push({ path: '/ai', query: { q: p.title } })"><van-icon name="chat-o" /> 问 AI 助手</span>
          <span v-if="canModerate" style="color:#b91c1c;margin-left:auto;font-weight:700" @click="modSheet = true"><van-icon name="shield-o" /> 版主治理</span>
        </div>
      </div>

      <!-- 评论区（二级楼中楼） -->
      <div class="section-title">全部回复 ({{ p.commentCount || 0 }})</div>
      <div class="card cmt-wrap">
        <div v-for="c in comments" :key="c.id" class="cmt">
          <div class="c-hd">
            <div class="av sm" :style="{ background: RANK_COLORS[c.authorRank || 1] || '#94a3b8' }" @click="$router.push('/member/' + c.memberId)">
              {{ (c.authorName || '牌').slice(0, 1) }}
            </div>
            <div class="c-who">
              <b>{{ c.authorName }}</b>
              <em v-if="c.authorZoneRole >= 1" class="r-tag mod">版主</em>
              <small>{{ c.floorNo }}楼 · {{ friendlyTime(c.createTime) }}</small>
            </div>
            <span class="c-like" :class="{ on: c.liked }" @click="likeCmt(c)"><van-icon :name="c.liked ? 'good-job' : 'good-job-o'" /> {{ c.likeCount || 0 }}</span>
          </div>
          <div class="c-body" @click="startReply(c)">{{ c.content }}</div>
          <div class="c-ops">
            <span @click="startReply(c)">回复</span>
            <span v-if="canModerate || c.memberId === myId" style="color:#dc2626" @click="delCmt(c.id)">删除</span>
          </div>
          <!-- 二级楼中楼 -->
          <div v-if="c.replies?.length" class="sub-list">
            <div v-for="sr in c.replies" :key="sr.id" class="sub-it">
              <b @click="$router.push('/member/' + sr.memberId)">{{ sr.authorName }}</b>
              <template v-if="sr.replyToName"> 回复 <b>{{ sr.replyToName }}</b></template>：
              <span @click="startReply(sr)">{{ sr.content }}</span>
              <em v-if="canModerate || sr.memberId === myId" class="sub-del" @click="delCmt(sr.id)">删</em>
            </div>
          </div>
        </div>
        <van-empty v-if="!comments.length" :image-size="64" description="暂无回复，来抢沙发吧！" />
      </div>

      <div style="height:76px" />
      <!-- 底部回复栏 -->
      <div class="reply-bar">
        <template v-if="p.isLocked === 1">
          <div class="locked-tip">🔒 该帖已被版主锁定评论</div>
        </template>
        <template v-else-if="zone?.needJoinPost === 1 && !joined && logged">
          <van-button block round size="small" type="primary" color="#c81e1e" @click="joinAndReply">加入「{{ zone.name }}」后即可回复</van-button>
        </template>
        <template v-else>
          <div v-if="replyTarget" class="rt-chip">
            回复 {{ replyTarget.authorName }} <van-icon name="cross" @click="replyTarget = null" />
          </div>
          <input v-model.trim="draft" type="text" maxlength="800" :placeholder="replyTarget ? `回复 ${replyTarget.authorName}...` : '文明交流，写下你的看法...'" @keyup.enter="submitReply" />
          <van-button size="small" round type="primary" color="#c81e1e" :loading="sending" :disabled="!draft" @click="submitReply">发送</van-button>
        </template>
      </div>
    </template>

    <!-- ⭐ 专区管理员（版主）治理面板 -->
    <van-action-sheet v-model:show="modSheet" title="版主治理面板（全程记入审计日志）" :actions="modActions" cancel-text="取消" @select="onModSelect" />

    <!-- 更多（举报 / 作者自删） -->
    <van-action-sheet v-model:show="moreSheet" :actions="moreActions" cancel-text="取消" @select="onMoreSelect" />

    <!-- 输入原因弹窗（删帖 / 举报 / 禁言） -->
    <van-dialog v-model:show="reasonDlg.show" :title="reasonDlg.title" show-cancel-button @confirm="confirmReason">
      <div style="padding:12px 16px">
        <div v-if="reasonDlg.mode === 'MUTE'" style="display:flex;gap:8px;margin-bottom:10px">
          <van-button v-for="d in [1,7,30]" :key="d" size="mini" round :type="reasonDlg.days === d ? 'danger' : 'default'" @click="reasonDlg.days = d">{{ d }}天</van-button>
        </div>
        <van-field v-model="reasonDlg.text" type="textarea" rows="3" placeholder="请输入原因说明（必填）" style="background:var(--ios-fill);border-radius:8px" />
      </div>
    </van-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import { del, get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import { friendlyTime, RANK_COLORS } from '@/utils'
import { useUserStore } from '@/store/user'
import NavBar from '@/components/NavBar.vue'

const route = useRoute(), router = useRouter(), user = useUserStore()
const logged = computed(() => !!getToken())
const myId = computed(() => user.member?.id)
const p = ref(null), zone = ref(null), joined = ref(false), canModerate = ref(false), isAuthor = ref(false), comments = ref([])
const draft = ref(''), replyTarget = ref(null), sending = ref(false)
const modSheet = ref(false), moreSheet = ref(false)
const reasonDlg = reactive({ show: false, mode: '', title: '', text: '', days: 7 })

const modActions = computed(() => {
  if (!p.value) return []
  return [
    { name: p.value.pinLevel >= 1 ? '取消专区置顶' : '📌 专区置顶', act: p.value.pinLevel >= 1 ? 'UNPIN' : 'PIN' },
    { name: p.value.isSunk === 1 ? '取消沉底（恢复正常排序）' : '⬇️ 沉底（新回复不再顶起）', act: p.value.isSunk === 1 ? 'UNSINK' : 'SINK' },
    { name: p.value.isEssence === 1 ? '取消加精' : '⭐ 加精（奖励作者 20 掼豆）', act: p.value.isEssence === 1 ? 'UNESSENCE' : 'ESSENCE', color: '#d97706' },
    { name: p.value.isLocked === 1 ? '🔓 解锁评论' : '🔒 锁定评论（禁止新回复）', act: p.value.isLocked === 1 ? 'UNLOCK' : 'LOCK' },
    { name: '🚫 禁言作者（本专区）', act: 'MUTE', color: '#dc2626' },
    { name: '🗑️ 删除帖子（通知作者）', act: 'DELETE_POST', color: '#dc2626' }
  ]
})
const moreActions = computed(() => {
  const arr = [{ name: '⚠️ 举报违规内容', act: 'REPORT' }]
  if (isAuthor.value) arr.push({ name: '🗑️ 删除我的帖子', act: 'DELETE_SELF', color: '#dc2626' })
  return arr
})

async function load() {
  const r = await get('/app/forum/posts/' + route.params.id)
  p.value = r.data?.post; zone.value = r.data?.zone; joined.value = !!r.data?.joined
  canModerate.value = !!r.data?.canModerate; isAuthor.value = !!r.data?.isAuthor
  comments.value = r.data?.comments || []
}
function ensureLogin() {
  if (!getToken()) { router.push({ path: '/login', query: { redirect: route.fullPath } }); return false }
  return true
}
function openRef() {
  const { refType, refId } = p.value
  if (refType === 'kb') router.push(refId === 13 ? '/about' : `/kb/doc/${refId}`)
  else if (refType === 'event') router.push(`/event/${refId}`)
  else if (refType === 'match') router.push(`/match/${refId}`)
  else if (refType === 'org') router.push(`/org/${refId}`)
}
async function dmAuthor() {
  if (!ensureLogin()) return
  const r = await post(`/app/im/convs/direct/${p.value.memberId}`)
  router.push('/chat/room/' + r.data.id)
}
async function toggleLike() {
  if (!ensureLogin()) return
  const r = await post(`/app/forum/posts/${p.value.id}/like`)
  p.value.liked = r.data.on; p.value.likeCount = Math.max(0, (p.value.likeCount || 0) + (r.data.on ? 1 : -1))
}
async function toggleFav() {
  if (!ensureLogin()) return
  const r = await post(`/app/forum/posts/${p.value.id}/fav`)
  p.value.faved = r.data.on; p.value.favCount = Math.max(0, (p.value.favCount || 0) + (r.data.on ? 1 : -1))
  showSuccessToast(r.msg)
}
async function likeCmt(c) {
  if (!ensureLogin()) return
  const r = await post(`/app/forum/comments/${c.id}/like`)
  c.liked = r.data.on; c.likeCount = Math.max(0, (c.likeCount || 0) + (r.data.on ? 1 : -1))
}
function startReply(c) { if (!ensureLogin()) return; replyTarget.value = c }
async function joinAndReply() {
  if (!ensureLogin()) return
  const r = await post(`/app/forum/zones/${zone.value.id}/join`)
  showSuccessToast(r.msg); joined.value = true
}
async function submitReply() {
  if (!ensureLogin() || !draft.value) return
  sending.value = true
  try {
    await post(`/app/forum/posts/${p.value.id}/reply`, { content: draft.value, parentId: replyTarget.value?.id || null })
    draft.value = ''; replyTarget.value = null; showSuccessToast('回复成功'); await load()
  } finally { sending.value = false }
}
async function delCmt(id) {
  await showConfirmDialog({ title: '删除回复', message: '确认删除该条回复？' })
  await del(`/app/forum/comments/${id}`); showSuccessToast('已删除'); load()
}
async function onModSelect(item) {
  modSheet.value = false
  if (item.act === 'DELETE_POST') {
    Object.assign(reasonDlg, { show: true, mode: 'DELETE_POST', title: '版主删帖（必填原因）', text: '违反专区文明竞技公约' })
    return
  }
  if (item.act === 'MUTE') {
    Object.assign(reasonDlg, { show: true, mode: 'MUTE', title: `禁言「${p.value.authorName}」`, text: '发布违规内容', days: 7 })
    return
  }
  const r = await post(`/app/forum/posts/${p.value.id}/moderate`, { action: item.act })
  showSuccessToast(r.msg || '操作成功'); load()
}
async function onMoreSelect(item) {
  moreSheet.value = false
  if (!ensureLogin()) return
  if (item.act === 'REPORT') {
    Object.assign(reasonDlg, { show: true, mode: 'REPORT', title: '举报违规帖子', text: '' })
  } else if (item.act === 'DELETE_SELF') {
    await showConfirmDialog({ title: '删除帖子', message: '确定删除自己发布的这条帖子吗？' })
    await post(`/app/forum/posts/${p.value.id}/moderate`, { action: 'DELETE_SELF' })
    showSuccessToast('已删除'); router.back()
  }
}
async function confirmReason() {
  const txt = reasonDlg.text.trim()
  if (!txt) return showToast('请填写原因')
  if (reasonDlg.mode === 'DELETE_POST') {
    await post(`/app/forum/posts/${p.value.id}/moderate`, { action: 'DELETE_POST', reason: txt })
    showSuccessToast('已删帖并通知作者'); router.back()
  } else if (reasonDlg.mode === 'MUTE') {
    await post(`/app/forum/zones/${p.value.zoneId}/mute/${p.value.memberId}`, { days: reasonDlg.days, reason: txt })
    showSuccessToast(`已禁言 ${reasonDlg.days} 天`)
  } else if (reasonDlg.mode === 'REPORT') {
    await post('/app/forum/report', { targetType: 'post', targetId: p.value.id, reason: txt })
    showSuccessToast('举报已提交')
  }
}

onMounted(() => { load(); user.load() })
</script>

<style scoped>
.mod-btn { font-size: 12.5px; font-weight: 700; color: #fff; background: #c81e1e; padding: 2px 10px; border-radius: 99px; }
.author-row { display: flex; align-items: center; gap: 10px; }
.av { width: 40px; height: 40px; border-radius: 50%; color: #fff; font-weight: 700; display: flex; align-items: center; justify-content: center; overflow: hidden; flex-shrink: 0; }
.av.sm { width: 30px; height: 30px; font-size: 12px; }
.av img { width: 100%; height: 100%; object-fit: cover; }
.au-info { flex: 1; min-width: 0; }
.au-nm { display: flex; align-items: center; gap: 5px; font-size: 14px; }
.au-info small { font-size: 11px; color: var(--ios-text-3); }
.r-tag { font-style: normal; font-size: 9.5px; padding: 1px 5px; border-radius: 4px; font-weight: 700; }
.r-tag.chief { background: #fee2e2; color: #b91c1c; } .r-tag.mod { background: #fef3c7; color: #b45309; }
.p-title { margin: 12px 0 8px; font-size: 18px; line-height: 1.4; }
.b-tag { font-size: 10px; font-weight: 800; padding: 1px 6px; border-radius: 4px; color: #fff; margin-right: 4px; vertical-align: middle; }
.b-tag.top2 { background: #dc2626; } .b-tag.top1 { background: #ea580c; }
.b-tag.ess { background: #d97706; } .b-tag.sk { background: #64748b; } .b-tag.lk { background: #475569; }
.p-body { font-size: 14.5px; line-height: 1.8; white-space: pre-wrap; color: var(--ios-text); }
.tag-row { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 10px; }
.tg { font-size: 11.5px; color: #991b1b; background: rgba(200,30,30,.08); padding: 2px 9px; border-radius: 99px; }
.ref-card { display: flex; align-items: center; gap: 8px; margin-top: 12px; padding: 10px 12px; border-radius: 10px; background: var(--ios-fill); font-size: 13px; font-weight: 600; cursor: pointer; }
.react-bar { display: flex; align-items: center; gap: 18px; margin-top: 14px; padding-top: 10px; border-top: .5px solid var(--ios-sep); font-size: 13px; color: var(--ios-text-2); }
.react-bar .on { color: #c81e1e; font-weight: 700; }
.cmt-wrap { padding: 4px 14px; }
.cmt { padding: 12px 0; border-bottom: .5px solid var(--ios-sep); }
.cmt:last-child { border-bottom: none; }
.c-hd { display: flex; align-items: center; gap: 8px; }
.c-who { flex: 1; font-size: 13px; display: flex; align-items: center; gap: 5px; flex-wrap: wrap; }
.c-who small { font-size: 11px; color: var(--ios-text-3); }
.c-like { font-size: 12px; color: var(--ios-text-3); } .c-like.on { color: #c81e1e; }
.c-body { margin: 6px 0 4px 38px; font-size: 13.5px; line-height: 1.6; white-space: pre-wrap; }
.c-ops { margin-left: 38px; display: flex; gap: 14px; font-size: 11.5px; color: var(--ios-text-3); }
.sub-list { margin: 8px 0 0 38px; background: var(--ios-fill); border-radius: 9px; padding: 8px 10px; display: flex; flex-direction: column; gap: 6px; font-size: 12.5px; line-height: 1.5; }
.sub-del { font-style: normal; color: #dc2626; margin-left: 8px; font-size: 11px; cursor: pointer; }
.reply-bar {
  position: fixed; left: 0; right: 0; bottom: 0; z-index: 30;
  background: var(--ios-card); border-top: .5px solid var(--ios-sep);
  padding: 8px 12px calc(8px + env(safe-area-inset-bottom));
  display: flex; flex-wrap: wrap; align-items: center; gap: 8px;
}
.rt-chip { width: 100%; font-size: 11.5px; color: #4338ca; display: flex; justify-content: space-between; align-items: center; }
.reply-bar input { flex: 1; height: 34px; border-radius: 99px; border: 1px solid var(--ios-sep); background: var(--ios-fill); color: var(--ios-text); padding: 0 12px; font-size: 13px; outline: none; }
.locked-tip { width: 100%; text-align: center; font-size: 12.5px; color: var(--ios-text-3); padding: 4px 0; }
</style>
