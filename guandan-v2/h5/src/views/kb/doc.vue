<template>
  <div class="page no-tab">
    <NavBar title="权威文档阅读">
      <template #right>
        <van-icon name="photo-o" size="20" color="#c81e1e" @click="makePoster" />
      </template>
    </NavBar>

    <template v-if="doc">
      <div class="doc-hd card card-pad">
        <div class="chips">
          <span class="chip red">{{ doc.categoryName || '知识库' }}</span>
          <span class="chip blue">{{ ({ COMMON:'通用口径', CN_STD:'国标试行', INTL_2026:'国际版39条' })[doc.rulePack] || '通用' }}</span>
          <span v-if="doc.docCode" class="chip gray">{{ doc.docCode }}</span>
        </div>
        <h2>{{ doc.title }}</h2>
        <div class="footnote meta">{{ doc.authorOrg }} · {{ doc.version }} · {{ doc.viewCount || 0 }} 阅读 · {{ chunks.length }} 切片</div>
        <p v-if="doc.summary" class="sum">{{ doc.summary }}</p>
      </div>

      <div class="segment" style="margin:0 16px 10px">
        <div :class="{ on: viewMode === 'chunks' }" @click="viewMode = 'chunks'">章节条款 ({{ chunks.length }})</div>
        <div :class="{ on: viewMode === 'full' }" @click="viewMode = 'full'">完整原文</div>
      </div>

      <template v-if="viewMode === 'chunks'">
        <div v-for="c in chunks" :id="'ck-' + c.id" :key="c.id" class="card card-pad ck-card" :class="{ hl: hlId === c.id }">
          <div class="ck-hd">
            <span class="ck-no">{{ c.clauseNo || c.chapter }}</span>
            <span class="ck-ch ellipsis">{{ c.chapter }}</span>
            <button type="button" class="ask-btn" @click="askAi(c)">问 AI ›</button>
          </div>
          <div class="ck-t">{{ c.title }}</div>
          <div class="ck-body">{{ c.content }}</div>
        </div>
      </template>
      <div v-else class="card card-pad full-body">{{ doc.contentMd }}</div>

      <div style="height:78px" />
      <div class="bottom-bar acts">
        <van-button round size="small" :plain="!liked" type="danger" icon="good-job-o" @click="likeDoc">赞 ({{ doc.likeCount || 0 }})</van-button>
        <van-button round size="small" plain type="primary" icon="photo-o" @click="makePoster">生成科普海报</van-button>
        <van-button round size="small" type="primary" color="#c81e1e" icon="chat-o" style="flex:1" @click="$router.push({ path: '/ai', query: { q: '请总结《' + doc.title + '》的核心要点' } })">问 AI 解读</van-button>
      </div>
    </template>

    <van-popup v-model:show="poster.show" round style="width:86vw;max-width:360px;padding:14px;text-align:center">
      <div style="font-weight:700;margin-bottom:8px">知识宣传日签海报</div>
      <img v-if="poster.url" :src="poster.url" alt="科普海报" style="width:100%;border-radius:10px;display:block" />
      <div style="display:flex;gap:8px;margin-top:10px">
        <van-button block round size="small" plain @click="poster.show = false">关闭</van-button>
        <van-button block round size="small" type="primary" color="#c81e1e" @click="downloadPoster">保存 PNG</van-button>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import QRCode from 'qrcode'
import { showSuccessToast, showToast } from 'vant'
import { get, post } from '@/api/request'
import NavBar from '@/components/NavBar.vue'

const route = useRoute(), router = useRouter()
const doc = ref(null), chunks = ref([]), viewMode = ref('chunks'), liked = ref(false)
const hlId = ref(Number(route.query.chunk || 0))
const poster = reactive({ show: false, url: '' })

async function likeDoc() {
  if (liked.value) return
  await post(`/app/kb/docs/${doc.value.id}/like`)
  liked.value = true
  doc.value.likeCount = (doc.value.likeCount || 0) + 1
  showSuccessToast('感谢点赞')
}
function askAi(c) {
  router.push({ path: '/ai', query: { q: `请通俗解读《${doc.value.title}》${c.clauseNo || ''}「${c.title}」的要点` } })
}
function wrapText(ctx, text, x, y, maxW, lineH, maxLines) {
  let line = '', count = 0
  for (const ch of String(text || '')) {
    if (ch === '\n' || ctx.measureText(line + ch).width > maxW) {
      count++
      if (count >= maxLines) { ctx.fillText(line + '…', x, y); return y + lineH }
      ctx.fillText(line, x, y); y += lineH; line = ch === '\n' ? '' : ch
    } else line += ch
  }
  if (line) { ctx.fillText(line, x, y); y += lineH }
  return y
}
async function makePoster() {
  try {
    const W = 720, H = 980
    const cvs = document.createElement('canvas')
    cvs.width = W; cvs.height = H
    const ctx = cvs.getContext('2d')
    const g = ctx.createLinearGradient(0, 0, W, H)
    g.addColorStop(0, '#991b1b'); g.addColorStop(1, '#1e1b24')
    ctx.fillStyle = g; ctx.fillRect(0, 0, W, H)
    ctx.fillStyle = '#fffdf7'
    ctx.fillRect(42, 110, W - 84, 670)
    ctx.fillStyle = '#fde68a'; ctx.font = 'bold 26px "PingFang SC",sans-serif'
    ctx.fillText('山城约掼 · 掼蛋权威知识日签', 46, 72)

    ctx.fillStyle = '#b91c1c'; ctx.font = 'bold 20px "PingFang SC",sans-serif'
    ctx.fillText(`【${doc.value.docCode || '权威科普'} · ${doc.value.categoryName || '知识库'}】`, 74, 168)
    ctx.fillStyle = '#111827'; ctx.font = 'bold 34px "PingFang SC",sans-serif'
    let y = wrapText(ctx, doc.value.title, 74, 224, W - 148, 46, 3)
    ctx.strokeStyle = '#e5e7eb'; ctx.beginPath(); ctx.moveTo(74, y + 6); ctx.lineTo(W - 74, y + 6); ctx.stroke()
    ctx.fillStyle = '#374151'; ctx.font = '23px "PingFang SC",sans-serif'
    const pick = chunks.value.find(c => c.id === hlId.value) || chunks.value[0]
    wrapText(ctx, pick ? pick.content : (doc.value.summary || ''), 74, y + 48, W - 148, 36, 11)

    const qr = await QRCode.toDataURL(`${location.origin}${location.pathname}#/kb/doc/${doc.value.id}`, { width: 136, margin: 1 })
    const im = await new Promise(r => { const i = new Image(); i.onload = () => r(i); i.src = qr })
    ctx.fillStyle = '#fff'; ctx.fillRect(54, 808, 140, 140); ctx.drawImage(im, 58, 812, 132, 132)
    ctx.fillStyle = '#fef3c7'; ctx.font = 'bold 24px "PingFang SC",sans-serif'
    ctx.fillText('扫码阅读全文 · 免费问 AI 助手', 218, 868)
    ctx.fillStyle = '#e5e7eb'; ctx.font = '18px "PingFang SC",sans-serif'
    ctx.fillText('重庆市沙坪坝区掼牌运动协会 · 山城约掼', 218, 908)

    poster.url = cvs.toDataURL('image/png'); poster.show = true
    post(`/app/kb/docs/${doc.value.id}/share`, null, { silent: true }).catch(() => {})
  } catch { showToast('生成海报失败') }
}
function downloadPoster() {
  const a = document.createElement('a'); a.href = poster.url; a.download = `${doc.value?.title || '科普日签'}.png`; a.click()
}

onMounted(async () => {
  const r = await get('/app/kb/docs/' + route.params.id)
  doc.value = r.data?.doc; chunks.value = r.data?.chunks || []
  if (!chunks.value.length) viewMode.value = 'full'
  if (hlId.value) {
    await nextTick()
    document.getElementById('ck-' + hlId.value)?.scrollIntoView({ behavior: 'smooth', block: 'center' })
  }
})
</script>

<style scoped>
.doc-hd h2 { margin: 8px 0 4px; font-size: 19px; line-height: 1.35; }
.chips { display: flex; gap: 6px; flex-wrap: wrap; }
.meta { margin-bottom: 6px; }
.sum { margin: 6px 0 0; font-size: 12.5px; color: var(--ios-text-2); line-height: 1.55; background: var(--ios-fill); padding: 8px 10px; border-radius: 8px; }
.ck-card { transition: all .2s; }
.ck-card.hl { border: 1.5px solid #c81e1e; background: rgba(200, 30, 30, .05); box-shadow: 0 4px 16px rgba(200, 30, 30, .14); }
.ck-hd { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; font-size: 11.5px; }
.ck-no { background: rgba(200, 30, 30, .12); color: #991b1b; font-weight: 700; padding: 1px 7px; border-radius: 5px; flex-shrink: 0; }
.ck-ch { color: var(--ios-text-3); flex: 1; }
.ask-btn { border: none; background: #eef2ff; color: #4338ca; font-size: 11px; font-weight: 700; padding: 2px 8px; border-radius: 99px; cursor: pointer; flex-shrink: 0; }
.ck-t { font-size: 14.5px; font-weight: 700; margin-bottom: 5px; }
.ck-body, .full-body { font-size: 13.5px; line-height: 1.8; white-space: pre-wrap; color: var(--ios-text-2); text-align: justify; }
.acts { display: flex; gap: 8px; align-items: center; }
</style>
