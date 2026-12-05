<template>
  <div class="room-page">
    <header class="rm-hd">
      <van-icon name="arrow-left" size="20" @click="$router.back()" />
      <div class="rm-t">
        <b class="ellipsis">{{ title }}</b>
        <small v-if="group">{{ group.memberCount }} 人 · 邀请码 {{ group.inviteCode }}<span v-if="group.muteAll === 1"> · 全员禁言</span></small>
        <small v-else-if="conv?.convType === 3">陌生人私信 · 回复前限发 3 条纯文字</small>
        <small v-else>好友私聊 · 实时同步</small>
      </div>
      <van-icon v-if="group" name="setting-o" size="21" @click="openGroupDrawer" />
      <van-icon v-else-if="peerId" name="user-o" size="20" @click="$router.push('/member/' + peerId)" />
    </header>

    <!-- 陌生人私信快捷条 -->
    <div v-if="conv?.convType === 3 && !isFriend && peerId" class="str-bar">
      <span>对方还不是你的好友</span>
      <div>
        <van-button size="mini" round type="primary" color="#c81e1e" @click="addPeer">加好友</van-button>
        <van-button size="mini" round plain @click="blockPeer" style="margin-left:6px">拉黑</van-button>
      </div>
    </div>

    <!-- 消息流 -->
    <main ref="scrollRef" class="rm-body">
      <div v-for="m in messages" :key="m.id" class="m-wrap" :class="m.msgType === 5 || m.status !== 0 ? 'sys' : (m.senderId === myId ? 'me' : 'other')">
        <div v-if="m.msgType === 5 || m.status !== 0" class="sys-pill">
          {{ m.status === 1 ? '撤回了一条消息' : m.content }}
        </div>
        <template v-else>
          <div v-if="m.senderId !== myId" class="av" :style="{ background: RANK_COLORS[m.senderRank || 1] || '#64748b' }" @click="$router.push('/member/' + m.senderId)">
            {{ (m.senderName || '友').slice(0, 1) }}
          </div>
          <div class="m-col">
            <div v-if="group && m.senderId !== myId" class="m-nm">{{ m.senderName }}</div>
            <div v-if="m.msgType === 4" class="biz-card" @click="openCard(m)">
              <div class="bc-tag">山城约掼 · 快捷卡片</div>
              <b>{{ m.content }}</b>
              <small>点击直达查看 ›</small>
            </div>
            <div v-else class="bubble" @click="m.senderId === myId && tryRecall(m)">{{ m.content }}</div>
            <small class="m-time">{{ String(m.createTime || '').slice(11, 16) }}</small>
          </div>
        </template>
      </div>
    </main>

    <!-- 底部输入栏 -->
    <footer class="rm-ft">
      <van-icon name="apps-o" size="22" color="var(--ios-text-2)" @click="cardSheet = true" />
      <input v-model.trim="draft" type="text" maxlength="1000" placeholder="输入消息（已开启涉赌合规过滤）…" @keyup.enter="sendText" />
      <button type="button" class="send-btn" :disabled="!draft || sending" @click="sendText">发送</button>
    </footer>

    <!-- 发送快捷业务卡片 -->
    <van-action-sheet v-model:show="cardSheet" title="发送快捷分享卡片" :actions="CARD_OPTS" cancel-text="取消" @select="sendCard" />

    <!-- 群组设置与成员治理抽屉 -->
    <van-popup v-model:show="grpDrawer" position="right" :style="{ width: '84vw', maxWidth: '340px', height: '100vh', display: 'flex', flexDirection: 'column', padding: '14px' }">
      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px">
        <b>群组信息与管理</b>
        <van-icon name="cross" size="18" @click="grpDrawer = false" />
      </div>
      <div v-if="grpDetail.group" style="flex:1;overflow-y:auto">
        <div class="gd-box">
          <div><b>{{ grpDetail.group.name }}</b></div>
          <div class="footnote" style="margin-top:4px">邀请码：<code>{{ grpDetail.group.inviteCode }}</code> <span style="color:#c81e1e;cursor:pointer" @click="copyCode">复制</span></div>
          <div class="footnote" style="margin-top:6px;line-height:1.5">公告：{{ grpDetail.group.notice || '暂无公告' }}</div>
        </div>
        <div v-if="grpDetail.myRole >= 1" class="gd-box" style="margin-top:10px">
          <div style="display:flex;justify-content:space-between;align-items:center;font-size:13px">
            <span>全员禁言（仅群主/管理可发）</span>
            <van-switch :model-value="grpDetail.group.muteAll === 1" size="18" active-color="#c81e1e" @update:model-value="toggleMuteAll" />
          </div>
          <van-button size="mini" plain type="primary" style="margin-top:8px" @click="editNotice">编辑群公告</van-button>
        </div>
        <div style="font-size:12.5px;font-weight:700;margin:12px 0 6px">群成员 ({{ (grpDetail.members || []).length }})</div>
        <div v-for="mb in grpDetail.members || []" :key="mb.id" class="gm-row">
          <span class="ellipsis">{{ mb.nickname }}</span>
          <em v-if="mb.role === 2" class="rt c">群主</em>
          <em v-else-if="mb.role === 1" class="rt m">管理</em>
          <div v-if="grpDetail.myRole > mb.role && mb.memberId !== myId" class="gm-ops">
            <span v-if="grpDetail.myRole === 2" @click="gmAct(mb, mb.role === 1 ? 'UNSET_ADMIN' : 'SET_ADMIN')">{{ mb.role === 1 ? '撤管' : '设管' }}</span>
            <span @click="gmAct(mb, 'MUTE')">禁言</span>
            <span style="color:#dc2626" @click="gmAct(mb, 'KICK')">移出</span>
          </div>
        </div>
      </div>
      <van-button block round size="small" type="danger" plain style="margin-top:12px" @click="quitGroup">
        {{ grpDetail.myRole >= 2 ? '解散该群组' : '退出群聊' }}
      </van-button>
    </van-popup>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import { get, post, put } from '@/api/request'
import { RANK_COLORS } from '@/utils'
import { useUserStore } from '@/store/user'

const CARD_OPTS = [
  { name: '🏛️ 分享《山城约掼俱乐部简介》', text: '山城约掼俱乐部官方简介', path: '/about' },
  { name: '🏆 分享 赛事大厅 / 近期比赛', text: '邀请你参加山城约掼正规瑞士轮赛事', path: '/event' },
  { name: '🃏 分享 约搭子大厅', text: '来山城约掼一起组桌打掼蛋！', path: '/match' },
  { name: '📚 分享 权威规则知识库 & 算分器', text: '掼蛋国标/国际版39条速查与4套积分试算', path: '/kb' },
  { name: '🤖 分享 掼蛋 AI 知识助手', text: '规则判罚争议？问问山城约掼 AI 助手', path: '/ai' }
]

const route = useRoute(), router = useRouter(), user = useUserStore()
const myId = computed(() => user.member?.id)
const conv = ref(null), group = ref(null), peerId = ref(null), isFriend = ref(false), title = ref('聊天室')
const messages = ref([]), draft = ref(''), sending = ref(false), scrollRef = ref(null)
const cardSheet = ref(false), grpDrawer = ref(false), grpDetail = ref({})
let pollTimer = null

const lastSeq = () => messages.value.length ? Number(messages.value[messages.value.length - 1].msgSeq || 0) : 0
async function scrollBottom() { await nextTick(); if (scrollRef.value) scrollRef.value.scrollTop = scrollRef.value.scrollHeight }

async function loadInitial() {
  const r = await get(`/app/im/convs/${route.params.id}/messages`)
  const d = r.data || {}
  conv.value = d.conv; group.value = d.group || null; peerId.value = d.peerId || null
  isFriend.value = !!d.isFriend; title.value = d.title || '聊天室'
  messages.value = d.messages || []
  scrollBottom()
}
async function pollNew() {
  try {
    const r = await get(`/app/im/convs/${route.params.id}/messages`, { afterSeq: lastSeq(), markRead: true }, { silent: true })
    const rows = r.data?.messages || []
    if (rows.length) {
      const seen = new Set(messages.value.map(x => x.id))
      for (const m of rows) { if (!seen.has(m.id)) messages.value.push(m) }
      scrollBottom()
    }
  } catch { /* ignore transient network blip */ }
}

async function sendText() {
  if (!draft.value || sending.value) return
  const text = draft.value; draft.value = ''; sending.value = true
  try {
    const cid = 'c-' + Date.now() + '-' + Math.random().toString(36).slice(2, 7)
    const r = await post(`/app/im/convs/${route.params.id}/messages`, { msgType: 1, content: text, clientMsgId: cid })
    if (r.data && !messages.value.some(x => x.id === r.data.id)) messages.value.push(r.data)
    scrollBottom()
  } catch { draft.value = text } finally { sending.value = false }
}
async function sendCard(it) {
  cardSheet.value = false
  const r = await post(`/app/im/convs/${route.params.id}/messages`, {
    msgType: 4, content: it.text, extraJson: JSON.stringify({ path: it.path }),
    clientMsgId: 'card-' + Date.now()
  })
  if (r.data) messages.value.push(r.data)
  scrollBottom()
}
function openCard(m) {
  try { const j = JSON.parse(m.extraJson || '{}'); if (j.path) router.push(j.path) } catch { /* ignore */ }
}
async function tryRecall(m) {
  try {
    await showConfirmDialog({ title: '撤回消息', message: '发送 2 分钟内可撤回该条消息，确认撤回？' })
    await post(`/app/im/messages/${m.id}/recall`)
    m.status = 1; m.content = '撤回了一条消息'; showSuccessToast('已撤回')
  } catch { /* cancel or expired */ }
}
async function addPeer() {
  await post('/app/im/friends/apply', { toMemberId: peerId.value, helloMsg: '你好，通过私信申请加你为好友', source: 'dm' })
  showSuccessToast('好友申请已发送')
}
async function blockPeer() {
  await showConfirmDialog({ title: '拉黑对方', message: '拉黑后将不再接收对方私信？' })
  await post(`/app/im/friends/${peerId.value}/block?block=true`); showSuccessToast('已拉黑'); router.back()
}

async function openGroupDrawer() {
  grpDetail.value = (await get(`/app/im/groups/${group.value.id}`)).data || {}
  grpDrawer.value = true
}
async function copyCode() {
  const c = grpDetail.value.group?.inviteCode || ''
  try { await navigator.clipboard.writeText(c); showSuccessToast('邀请码已复制：' + c) } catch { showToast(c) }
}
async function toggleMuteAll(v) {
  await put(`/app/im/groups/${group.value.id}`, { muteAll: v ? 1 : 0 })
  grpDetail.value.group.muteAll = v ? 1 : 0; group.value.muteAll = v ? 1 : 0
  showSuccessToast(v ? '已开启全员禁言' : '已关闭全员禁言')
}
async function editNotice() {
  const txt = window.prompt('请输入新群公告', grpDetail.value.group.notice || '')
  if (txt === null) return
  await put(`/app/im/groups/${group.value.id}`, { notice: txt })
  grpDetail.value.group.notice = txt; showSuccessToast('公告已更新')
}
async function gmAct(mb, action) {
  await post(`/app/im/groups/${group.value.id}/members/${mb.memberId}`, { action, muteHours: 24 })
  showSuccessToast('操作已生效'); openGroupDrawer()
}
async function quitGroup() {
  const owner = grpDetail.value.myRole >= 2
  await showConfirmDialog({ title: owner ? '解散群组' : '退出群聊', message: owner ? '解散后不可恢复，确认继续？' : '确认退出该群？' })
  await post(`/app/im/groups/${group.value.id}/quit`); showSuccessToast(owner ? '群组已解散' : '已退群'); router.replace('/chat')
}

onMounted(async () => {
  await user.load()
  await loadInitial()
  pollTimer = setInterval(pollNew, 3000)
})
onUnmounted(() => clearInterval(pollTimer))
</script>

<style scoped>
.room-page { height: 100vh; display: flex; flex-direction: column; background: var(--ios-bg); overflow: hidden; }
.rm-hd { display: flex; align-items: center; gap: 10px; padding: calc(10px + env(safe-area-inset-top)) 14px 10px; background: var(--ios-card); border-bottom: .5px solid var(--ios-sep); flex-shrink: 0; }
.rm-t { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.rm-t b { font-size: 16px; } .rm-t small { font-size: 10.5px; color: var(--ios-text-3); }
.str-bar { display: flex; justify-content: space-between; align-items: center; padding: 7px 14px; background: #fef3c7; color: #92400e; font-size: 12px; flex-shrink: 0; }
.rm-body { flex: 1; overflow-y: auto; padding: 12px; display: flex; flex-direction: column; gap: 12px; }
.m-wrap { display: flex; gap: 8px; align-items: flex-start; }
.m-wrap.me { justify-content: flex-end; }
.m-wrap.sys { justify-content: center; }
.sys-pill { font-size: 11px; color: var(--ios-text-3); background: rgba(148,163,184,.16); padding: 3px 10px; border-radius: 99px; max-width: 85%; text-align: center; }
.av { width: 34px; height: 34px; border-radius: 50%; color: #fff; font-weight: 700; font-size: 13px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.m-col { display: flex; flex-direction: column; max-width: 76%; }
.m-wrap.me .m-col { align-items: flex-end; }
.m-nm { font-size: 11px; color: var(--ios-text-3); margin-bottom: 2px; }
.bubble { padding: 9px 12px; border-radius: 13px; font-size: 14px; line-height: 1.5; word-break: break-word; background: var(--ios-card); color: var(--ios-text); border: .5px solid var(--ios-sep); }
.m-wrap.me .bubble { background: linear-gradient(135deg, #c81e1e, #991b1b); color: #fff; border: none; }
.biz-card { padding: 10px 12px; border-radius: 12px; background: var(--ios-card); border: 1px solid rgba(200,30,30,.3); display: flex; flex-direction: column; gap: 3px; min-width: 190px; cursor: pointer; }
.bc-tag { font-size: 10px; color: #c81e1e; font-weight: 700; }
.biz-card b { font-size: 13.5px; color: var(--ios-text); }
.biz-card small { font-size: 11px; color: #4338ca; }
.m-time { font-size: 10px; color: var(--ios-text-3); margin-top: 2px; }
.rm-ft { display: flex; align-items: center; gap: 8px; padding: 8px 12px calc(8px + env(safe-area-inset-bottom)); background: var(--ios-card); border-top: .5px solid var(--ios-sep); flex-shrink: 0; }
.rm-ft input { flex: 1; height: 36px; border-radius: 99px; border: 1px solid var(--ios-sep); background: var(--ios-fill); color: var(--ios-text); padding: 0 13px; font-size: 13.5px; outline: none; }
.send-btn { border: none; height: 36px; padding: 0 16px; border-radius: 99px; background: #c81e1e; color: #fff; font-weight: 700; font-size: 13px; cursor: pointer; }
.send-btn:disabled { opacity: .45; }
.gd-box { background: var(--ios-fill); padding: 10px 12px; border-radius: 10px; font-size: 13px; }
.gm-row { display: flex; align-items: center; gap: 6px; padding: 8px 2px; border-bottom: .5px solid var(--ios-sep); font-size: 13px; }
.rt { font-style: normal; font-size: 10px; padding: 0 5px; border-radius: 4px; font-weight: 700; }
.rt.c { background: #fee2e2; color: #b91c1c; } .rt.m { background: #fef3c7; color: #b45309; }
.gm-ops { margin-left: auto; display: flex; gap: 8px; font-size: 11px; color: #4338ca; cursor: pointer; }
</style>
