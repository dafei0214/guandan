<template>
  <div class="ai-page">
    <header class="ai-hd">
      <van-icon name="arrow-left" size="20" @click="$router.back()" />
      <div class="ai-title">
        <b>掼蛋 AI 知识助手</b>
        <small>{{ quota ? `${quota.mode === 'online_llm' ? quota.model : '权威知识库 RAG'} · 今日余 ${quota.remain}/${quota.limit} 次` : '游客试用模式 · 基于 8 份权威规则' }}</small>
      </div>
      <div class="ai-ops">
        <van-icon v-if="logged" name="clock-o" size="20" @click="sessShow = true; loadSessions()" />
        <van-icon name="plus" size="20" @click="newChat" />
      </div>
    </header>

    <!-- 场景与规则口径栏 -->
    <div class="scene-bar">
      <div class="scenes">
        <span v-for="s in SCENES" :key="s.k" :class="{ on: scene === s.k }" @click="scene = s.k">{{ s.n }}</span>
      </div>
      <select v-model="rulePack" class="pack-sel">
        <option value="ALL">双口径</option>
        <option value="CN_STD">国标试行</option>
        <option value="INTL_2026">国际版39条</option>
      </select>
    </div>

    <!-- 聊天消息流 -->
    <main ref="scrollRef" class="chat-body">
      <div v-if="!messages.length" class="welcome">
        <img src="/logo.png" alt="山城约掼" class="w-logo" />
        <h3>你好，我是山城约掼 AI 知识助手</h3>
        <p>已录入 8 份权威掼蛋竞赛规则、国际版 39 条判罚、唐门技巧口诀、4 套积分规则、GB-GP-2026-003 等级规范与俱乐部简介，回答附原文条款溯源。</p>
        <div class="hot-hd">🔥 热门提问（点选即答）</div>
        <div class="hot-list">
          <button v-for="h in hotQuestions" :key="h.q" type="button" class="hot-chip" @click="send(h.q, h.scene)">{{ h.q }}</button>
        </div>
      </div>

      <template v-else>
        <div v-for="(m, idx) in messages" :key="m.id || ('tmp-' + idx)" class="msg" :class="m.role">
          <div class="bubble">
            <div class="md" v-html="renderMd(m.content)" />
            <!-- 溯源引用卡片 -->
            <div v-if="m.role === 'assistant' && m.citations?.length" class="cits">
              <div class="cit-hd" @click="m._open = !m._open">
                <span>📚 参考依据（{{ m.citations.length }} 条权威条款）</span>
                <van-icon :name="m._open ? 'arrow-up' : 'arrow-down'" />
              </div>
              <div v-if="m._open !== false" class="cit-list">
                <div v-for="c in m.citations" :key="c.chunkId" class="cit-it" @click="$router.push(`/kb/doc/${c.docId}?chunk=${c.chunkId}`)">
                  <b>《{{ c.docTitle }}》<em v-if="c.clauseNo">· {{ c.clauseNo }}</em></b>
                  <span class="ellipsis">{{ c.snippet }}</span>
                </div>
              </div>
            </div>
            <!-- 👍 👎 反馈与耗时（游客/登录均展示真实算力模型徽标） -->
            <div v-if="m.role === 'assistant' && (m.id || m.modelName)" class="msg-ft">
              <span class="model-tag">{{ m.modelName === 'local-rag' ? '本地权威RAG' : m.modelName === 'compliance-guard' ? '合规护栏' : `WorkBuddy · ${m.modelName}` }}{{ m.latencyMs ? ` · ${m.latencyMs}ms` : '' }}</span>
              <span v-if="logged && m.id" class="fb-btns">
                <van-icon name="good-job-o" :color="m.feedback === 1 ? '#16a34a' : ''" @click="rate(m, 1)" />
                <van-icon name="good-job-o" class="flip" :color="m.feedback === -1 ? '#dc2626' : ''" @click="rate(m, -1)" />
              </span>
            </div>
          </div>
          <!-- 追问推荐 -->
          <div v-if="m.role === 'assistant' && m.followUps?.length && idx === messages.length - 1" class="fups">
            <span v-for="fq in m.followUps" :key="fq" @click="send(fq)">{{ fq }}</span>
          </div>
        </div>
      </template>

      <div v-if="sending" class="msg assistant"><div class="bubble"><van-loading size="16">正在检索权威条文并生成解答…</van-loading></div></div>
    </main>

    <!-- 底部输入与合规声明 -->
    <footer class="ai-foot">
      <div class="input-row">
        <input v-model.trim="draft" type="text" maxlength="500" placeholder="输入规则、判罚、算分、技巧或平台问题…" @keyup.enter="send()" />
        <button type="button" class="send-btn" :disabled="!draft || sending" @click="send()">发送</button>
      </div>
      <div class="disclaimer">AI 基于权威知识库生成，正式赛场争议请以当值裁判长裁决为准 · 严禁涉赌与作弊咨询</div>
    </footer>

    <!-- 历史会话抽屉 -->
    <van-popup v-model:show="sessShow" position="left" :style="{ width: '78vw', maxWidth: '300px', height: '100vh', display: 'flex', flexDirection: 'column', padding: '14px' }">
      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
        <b>历史对话</b>
        <van-button size="mini" round type="primary" color="#c81e1e" @click="newChat(); sessShow = false">+ 新对话</van-button>
      </div>
      <div style="flex:1;overflow-y:auto">
        <div v-for="s in sessions" :key="s.id" class="sess-it" :class="{ on: sessionId === s.id }" @click="openSession(s)">
          <div class="ellipsis">{{ s.title }}</div>
          <van-icon name="delete-o" size="15" color="#94a3b8" @click.stop="delSession(s.id)" />
        </div>
        <van-empty v-if="!sessions.length" :image-size="60" description="暂无历史对话" />
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { showSuccessToast } from 'vant'
import { del, get, post } from '@/api/request'
import { getToken } from '@/utils/auth'

const SCENES = [
  { k: 'general', n: '综合' },
  { k: 'referee', n: '⚖️判罚' },
  { k: 'coach', n: '🃏教练' },
  { k: 'rank', n: '🏅等级' },
  { k: 'guide', n: '📱向导' }
]
const route = useRoute()
const logged = ref(!!getToken())
const scene = ref(String(route.query.scene || 'general'))
const rulePack = ref('ALL')
const quota = ref(null), hotQuestions = ref([]), sessions = ref([]), sessionId = ref(null)
const messages = ref([]), draft = ref(''), sending = ref(false), sessShow = ref(false), scrollRef = ref(null)

function escHtml(s) {
  return String(s || '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]))
}
function renderMd(raw) {
  let h = escHtml(raw)
  h = h.replace(/^#{1,3} (.+)$/gm, '<h4>$1</h4>')
  h = h.replace(/^&gt; (.+)$/gm, '<blockquote>$1</blockquote>')
  h = h.replace(/\*\*(.+?)\*\*/g, '<b>$1</b>')
  h = h.replace(/`([^`]+)`/g, '<code>$1</code>')
  h = h.replace(/^- (.+)$/gm, '• $1')
  return h.replace(/\n/g, '<br/>')
}
function parseCits(json) {
  if (!json) return []
  try { const a = JSON.parse(json); return Array.isArray(a) ? a : [] } catch { return [] }
}
async function scrollBottom() {
  await nextTick()
  if (scrollRef.value) scrollRef.value.scrollTop = scrollRef.value.scrollHeight
}

function newChat() { sessionId.value = null; messages.value = [] }
async function loadSessions() {
  if (!logged.value) return
  sessions.value = (await get('/app/ai/sessions')).data || []
}
async function openSession(s) {
  sessionId.value = s.id; scene.value = s.scene || 'general'; rulePack.value = s.rulePack || 'ALL'
  const rows = (await get(`/app/ai/sessions/${s.id}/messages`)).data || []
  messages.value = rows.map(r => ({ ...r, citations: parseCits(r.citationsJson), _open: false }))
  sessShow.value = false
  scrollBottom()
}
async function delSession(id) {
  await del(`/app/ai/sessions/${id}`)
  if (sessionId.value === id) newChat()
  loadSessions()
}

async function send(preset, presetScene) {
  const q = (preset ?? draft.value).trim()
  if (!q || sending.value) return
  if (presetScene) scene.value = presetScene
  draft.value = ''
  messages.value.push({ role: 'user', content: q })
  sending.value = true
  scrollBottom()
  try {
    if (logged.value) {
      const r = await post('/app/ai/chat', { sessionId: sessionId.value, question: q, scene: scene.value, rulePack: rulePack.value }, { timeout: 60000 })
      const d = r.data || {}
      sessionId.value = d.session?.id || sessionId.value
      quota.value = d.quota || quota.value
      const am = d.assistantMessage || { role: 'assistant', content: '' }
      messages.value.push({ ...am, citations: d.citations || [], followUps: d.followUps || [], _open: true })
    } else {
      const r = await post('/app/ai/guest-ask', { question: q, rulePack: rulePack.value }, { timeout: 60000 })
      const d = r.data || {}
      messages.value.push({ role: 'assistant', content: d.answer || '', modelName: d.modelName || 'local-rag', citations: d.citations || [], followUps: d.followUps || [], _open: true })
    }
  } catch {
    if (!draft.value) draft.value = q
  } finally {
    sending.value = false
    scrollBottom()
  }
}

async function rate(m, val) {
  const next = m.feedback === val ? 0 : val
  await post(`/app/ai/messages/${m.id}/feedback`, { feedback: next })
  m.feedback = next
  if (next !== 0) showSuccessToast(next === 1 ? '已点赞，感谢鼓励' : '已记录反馈，将持续优化知识库')
}

onMounted(async () => {
  hotQuestions.value = (await get('/app/ai/hot-questions')).data || []
  if (logged.value) {
    try { quota.value = (await get('/app/ai/quota', null, { silent: true })).data } catch { /* ignore */ }
  }
  if (route.query.q) send(String(route.query.q))
})
</script>

<style scoped>
.ai-page { height: 100vh; display: flex; flex-direction: column; background: var(--ios-bg); overflow: hidden; }
.ai-hd {
  display: flex; align-items: center; gap: 10px;
  padding: calc(10px + env(safe-area-inset-top)) 14px 10px;
  background: var(--ios-card); border-bottom: .5px solid var(--ios-sep); flex-shrink: 0;
}
.ai-title { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.ai-title b { font-size: 16px; }
.ai-title small { font-size: 11px; color: var(--ios-text-3); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.ai-ops { display: flex; gap: 14px; }

.scene-bar { display: flex; align-items: center; gap: 8px; padding: 8px 12px; background: var(--ios-card); border-bottom: .5px solid var(--ios-sep); flex-shrink: 0; }
.scenes { flex: 1; display: flex; gap: 6px; overflow-x: auto; scrollbar-width: none; }
.scenes span { flex-shrink: 0; font-size: 12px; padding: 4px 10px; border-radius: 99px; background: var(--ios-fill); color: var(--ios-text-2); }
.scenes span.on { background: #c81e1e; color: #fff; font-weight: 700; }
.pack-sel { border: 1px solid var(--ios-sep); border-radius: 8px; background: var(--ios-fill); color: var(--ios-text); font-size: 11.5px; padding: 4px 6px; font-weight: 600; }

.chat-body { flex: 1; overflow-y: auto; padding: 14px 12px; display: flex; flex-direction: column; gap: 12px; }
.welcome { text-align: center; padding: 16px 8px; }
.w-logo { width: 58px; height: 58px; border-radius: 15px; box-shadow: 0 6px 16px rgba(185,28,28,.22); }
.welcome h3 { margin: 10px 0 6px; font-size: 17px; }
.welcome p { margin: 0 10px 14px; font-size: 12.5px; color: var(--ios-text-2); line-height: 1.6; }
.hot-hd { text-align: left; font-size: 12.5px; font-weight: 700; margin: 4px 4px 8px; color: var(--ios-text-2); }
.hot-list { display: flex; flex-direction: column; gap: 7px; }
.hot-chip { text-align: left; padding: 10px 12px; border-radius: 11px; border: .5px solid var(--ios-sep); background: var(--ios-card); color: var(--ios-text); font-size: 13px; cursor: pointer; }

.msg { display: flex; flex-direction: column; max-width: 90%; }
.msg.user { align-self: flex-end; }
.msg.assistant { align-self: flex-start; width: 92%; }
.bubble { padding: 10px 13px; border-radius: 14px; font-size: 13.5px; line-height: 1.65; word-break: break-word; }
.msg.user .bubble { background: linear-gradient(135deg, #c81e1e, #991b1b); color: #fff; border-bottom-right-radius: 4px; }
.msg.assistant .bubble { background: var(--ios-card); color: var(--ios-text); border: .5px solid var(--ios-sep); border-bottom-left-radius: 4px; }
.md :deep(h4) { margin: 6px 0 4px; font-size: 14.5px; color: #991b1b; }
:global(html.dark) .md :deep(h4) { color: #fca5a5; }
.md :deep(code) { background: rgba(15,23,42,.08); padding: 1px 5px; border-radius: 4px; font-size: 12px; }
.md :deep(blockquote) { margin: 8px 0 0; padding: 6px 9px; border-left: 3px solid #d97706; background: rgba(245,158,11,.08); font-size: 11.5px; color: var(--ios-text-2); border-radius: 0 6px 6px 0; }

.cits { margin-top: 10px; padding-top: 8px; border-top: .5px dashed var(--ios-sep); }
.cit-hd { display: flex; justify-content: space-between; align-items: center; font-size: 11.5px; font-weight: 700; color: #4338ca; cursor: pointer; }
.cit-list { display: flex; flex-direction: column; gap: 6px; margin-top: 6px; }
.cit-it { background: var(--ios-fill); padding: 6px 9px; border-radius: 8px; display: flex; flex-direction: column; gap: 2px; font-size: 11.5px; cursor: pointer; }
.cit-it b { color: var(--ios-text); } .cit-it em { font-style: normal; color: #c81e1e; font-weight: 600; }
.cit-it span { color: var(--ios-text-3); font-size: 11px; }

.msg-ft { margin-top: 8px; display: flex; justify-content: space-between; align-items: center; font-size: 11px; color: var(--ios-text-3); }
.fb-btns { display: flex; gap: 14px; font-size: 16px; }
.flip { transform: rotate(180deg); }
.fups { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 7px; }
.fups span { font-size: 11.5px; padding: 4px 10px; border-radius: 99px; background: var(--ios-card); border: .5px solid rgba(200,30,30,.3); color: #991b1b; cursor: pointer; }

.ai-foot { flex-shrink: 0; background: var(--ios-card); border-top: .5px solid var(--ios-sep); padding: 8px 12px calc(8px + env(safe-area-inset-bottom)); }
.input-row { display: flex; gap: 8px; align-items: center; }
.input-row input { flex: 1; height: 38px; border-radius: 99px; border: 1px solid var(--ios-sep); background: var(--ios-fill); color: var(--ios-text); padding: 0 14px; font-size: 13.5px; outline: none; }
.send-btn { border: none; height: 38px; padding: 0 18px; border-radius: 99px; background: linear-gradient(135deg, #c81e1e, #991b1b); color: #fff; font-weight: 700; font-size: 13.5px; cursor: pointer; }
.send-btn:disabled { opacity: .45; }
.disclaimer { text-align: center; font-size: 10px; color: var(--ios-text-3); margin-top: 5px; }
.sess-it { display: flex; align-items: center; justify-content: space-between; gap: 8px; padding: 10px; border-radius: 9px; font-size: 13px; margin-bottom: 4px; background: var(--ios-fill); }
.sess-it.on { border: 1px solid #c81e1e; color: #c81e1e; font-weight: 700; }
</style>
