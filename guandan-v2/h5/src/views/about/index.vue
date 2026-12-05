<template>
  <div class="page no-tab about-page">
    <NavBar title="平台简介">
      <template #right>
        <van-icon name="photo-o" size="20" color="var(--ios-red)" @click="makePoster" />
      </template>
    </NavBar>

    <!-- 皇家红金品牌 Hero -->
    <div class="hero">
      <div class="hero-top">
        <img src="/logo.png" alt="山城约掼" class="hero-logo" />
        <div>
          <span class="assoc-tag">重庆市沙坪坝区掼牌运动协会体系</span>
          <h1>{{ info.name || '山城约掼俱乐部' }}</h1>
        </div>
      </div>
      <p class="slogan">{{ info.slogan || '以牌会友 · 竞技修身 · 链接圈层 · 赋能社交' }}</p>
      <div class="dir-pills">
        <span v-for="d in info.directions || []" :key="d">{{ d }}</span>
      </div>
    </div>

    <!-- 导语概览 -->
    <div class="card card-pad lead">
      {{ leadPara }}
    </div>

    <!-- 四大核心业务板块 -->
    <div class="section-title">核心业务板块</div>
    <div class="pillars">
      <div v-for="p in info.pillars || []" :key="p.no" class="card p-card">
        <div class="p-hd"><span class="p-no">{{ p.no }}</span><b>{{ p.title }}</b></div>
        <p>{{ p.desc }}</p>
      </div>
    </div>

    <!-- 发展理念 -->
    <div class="section-title">发展理念</div>
    <div class="card values">
      <div v-for="v in info.values || []" :key="v" class="val-it">
        <van-icon name="shield-o" color="#c81e1e" size="18" />
        <b>{{ v }}</b>
      </div>
    </div>

    <!-- 官方完整原文（实时联动 PC 后台 SCYG-ABOUT-001） -->
    <div class="section-title">
      官方简介全文
      <span class="more" @click="showFull = !showFull">{{ showFull ? '收起' : '展开全文' }}</span>
    </div>
    <div v-if="showFull" class="card card-pad full-text">
      <template v-for="(ln, idx) in bodyLines" :key="idx">
        <h3 v-if="/^[一二三四五六]、/.test(ln)" class="ft-h">{{ ln }}</h3>
        <h4 v-else-if="/^\d+[、.]/.test(ln)" class="ft-h2">{{ ln }}</h4>
        <p v-else class="ft-p">{{ ln }}</p>
      </template>
    </div>

    <!-- 快捷联动卡片 -->
    <van-cell-group inset style="margin-top:12px">
      <van-cell icon="flag-o" title="近期正规赛事报名" value="瑞士轮积分赛" is-link to="/event" />
      <van-cell icon="notes-o" title="权威掼蛋知识库与科普宣传" value="规则 · 判罚 · 答题" is-link to="/kb" />
      <van-cell icon="chat-o" title="向 AI 知识助手提问" value="秒答规则与判罚" is-link to="/ai?q=介绍一下山城约掼俱乐部？" />
      <van-cell icon="cluster-o" title="俱乐部与合作基地" is-link to="/orgs" />
      <van-cell icon="add-square" title="申请入驻与团体赛事定制" is-link to="/mine/join" />
    </van-cell-group>

    <div class="op-foot">
      <div>运营主体</div>
      <b>{{ info.operator || '重庆市沙坪坝区掼牌运动协会 · 山城约掼俱乐部' }}</b>
      <small>倡导绿色健康智力竞技 · 纯积分段位评定服务</small>
    </div>

    <div style="height:78px" />
    <div class="bottom-bar dual">
      <van-button round plain type="primary" color="#c81e1e" icon="photo-o" style="flex:1" @click="makePoster">生成宣传海报</van-button>
      <van-button round type="primary" color="linear-gradient(135deg,#c81e1e,#991b1b)" style="flex:1.2" @click="$router.push('/event')">参与赛事 / 入驻</van-button>
    </div>

    <van-popup v-model:show="poster.show" round style="width:86vw;max-width:360px;padding:14px;text-align:center">
      <div style="font-weight:700;margin-bottom:8px">山城约掼 · 官方品牌宣传海报</div>
      <img v-if="poster.url" :src="poster.url" alt="宣传海报" style="width:100%;border-radius:10px;display:block" />
      <div class="footnote" style="margin:8px 0">长按图片保存或转发给好友 / 微信群</div>
      <div style="display:flex;gap:8px">
        <van-button block round size="small" plain @click="poster.show = false">关闭</van-button>
        <van-button block round size="small" type="primary" color="#c81e1e" @click="downloadPoster">保存 PNG</van-button>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import QRCode from 'qrcode'
import { showToast } from 'vant'
import { get, post } from '@/api/request'
import NavBar from '@/components/NavBar.vue'

const info = ref({ directions: [], pillars: [], values: [], doc: null })
const showFull = ref(true)
const poster = reactive({ show: false, url: '' })

const bodyLines = computed(() => {
  const txt = info.value.doc?.contentMd || ''
  return txt.split(/\r?\n/).map(s => s.trim()).filter(s => s && s !== '山城约掼俱乐部简介')
})
const leadPara = computed(() => bodyLines.value[0] || '山城约掼俱乐部，隶属于重庆市沙坪坝区掼牌运动协会体系，是立足重庆主城、辐射全市高校、商会、企事业单位的专业化、竞技化、高端圈层化掼蛋运动交流平台。')

async function makePoster() {
  try {
    const W = 750, H = 1080
    const cvs = document.createElement('canvas')
    cvs.width = W; cvs.height = H
    const ctx = cvs.getContext('2d')
    const grad = ctx.createLinearGradient(0, 0, W, H)
    grad.addColorStop(0, '#991b1b')
    grad.addColorStop(0.55, '#5c0f14')
    grad.addColorStop(1, '#1c1214')
    ctx.fillStyle = grad
    ctx.fillRect(0, 0, W, H)

    // Gold border
    ctx.strokeStyle = 'rgba(253,230,138,0.55)'
    ctx.lineWidth = 4
    ctx.strokeRect(28, 28, W - 56, H - 56)

    // Load logo
    const logo = await new Promise(resolve => {
      const im = new Image()
      im.crossOrigin = 'anonymous'
      im.onload = () => resolve(im)
      im.onerror = () => resolve(null)
      im.src = import.meta.env.BASE_URL + 'logo.png'
    })
    if (logo) {
      ctx.save()
      ctx.beginPath()
      ctx.roundRect?.(305, 68, 140, 140, 26)
      ctx.clip()
      ctx.drawImage(logo, 305, 68, 140, 140)
      ctx.restore()
    }

    ctx.textAlign = 'center'
    ctx.fillStyle = '#fef3c7'
    ctx.font = 'bold 48px "PingFang SC","Microsoft YaHei",sans-serif'
    ctx.fillText('山城约掼俱乐部', W / 2, 268)
    ctx.fillStyle = '#fde68a'
    ctx.font = '24px "PingFang SC","Microsoft YaHei",sans-serif'
    ctx.fillText(info.value.slogan || '以牌会友 · 竞技修身 · 链接圈层 · 赋能社交', W / 2, 314)

    // Pillars box
    ctx.fillStyle = 'rgba(255,255,255,0.08)'
    ctx.fillRect(62, 360, W - 124, 410)
    ctx.textAlign = 'left'
    const items = info.value.pillars || []
    items.forEach((p, i) => {
      const y = 415 + i * 92
      ctx.fillStyle = '#fbbf24'
      ctx.font = 'bold 26px "PingFang SC","Microsoft YaHei",sans-serif'
      ctx.fillText(`${p.no}  ${p.title}`, 96, y)
      ctx.fillStyle = '#f3f4f6'
      ctx.font = '20px "PingFang SC","Microsoft YaHei",sans-serif'
      const d = String(p.desc || '')
      ctx.fillText(d.slice(0, 28) + (d.length > 28 ? '…' : ''), 96, y + 34)
    })

    // QR footer
    const url = `${location.origin}${location.pathname}#/about`
    const qrData = await QRCode.toDataURL(url, { width: 160, margin: 1 })
    const qrImg = await new Promise(resolve => { const im = new Image(); im.onload = () => resolve(im); im.src = qrData })
    ctx.fillStyle = '#fff'
    ctx.fillRect(74, 815, 168, 168)
    ctx.drawImage(qrImg, 80, 821, 156, 156)

    ctx.fillStyle = '#fef3c7'
    ctx.font = 'bold 26px "PingFang SC","Microsoft YaHei",sans-serif'
    ctx.fillText('扫码了解山城约掼', 272, 875)
    ctx.fillStyle = '#e5e7eb'
    ctx.font = '20px "PingFang SC","Microsoft YaHei",sans-serif'
    ctx.fillText('正规赛事 · 等级认定 · 圈层社交 · AI规则助手', 272, 916)
    ctx.fillStyle = '#fde68a'
    ctx.font = '18px "PingFang SC","Microsoft YaHei",sans-serif'
    ctx.fillText('重庆市沙坪坝区掼牌运动协会', 272, 962)

    poster.url = cvs.toDataURL('image/png')
    poster.show = true
    if (info.value.doc?.id) post(`/app/kb/docs/${info.value.doc.id}/share`, null, { silent: true }).catch(() => {})
  } catch {
    showToast('海报生成失败，请重试')
  }
}
function downloadPoster() {
  const a = document.createElement('a')
  a.href = poster.url
  a.download = '山城约掼俱乐部简介海报.png'
  a.click()
}

onMounted(async () => {
  const r = await get('/app/kb/about')
  info.value = r.data || info.value
})
</script>

<style scoped>
.hero {
  margin: 10px 14px 12px; border-radius: 18px; padding: 20px 18px 16px; color: #fef3c7;
  background: radial-gradient(circle at 85% 15%, #dc2626 0%, #881337 52%, #2b0c12 100%);
  box-shadow: 0 12px 28px rgba(153, 27, 27, .28);
}
.hero-top { display: flex; align-items: center; gap: 14px; }
.hero-logo { width: 62px; height: 62px; border-radius: 15px; box-shadow: 0 6px 16px rgba(0,0,0,.35); border: 1.5px solid rgba(253,230,138,.6); flex-shrink: 0; }
.assoc-tag { display: inline-block; font-size: 11px; padding: 2px 9px; border-radius: 99px; background: rgba(253,230,138,.18); border: .5px solid rgba(253,230,138,.45); color: #fde68a; }
.hero h1 { margin: 6px 0 0; font-size: 23px; font-weight: 900; letter-spacing: 1px; color: #fff; }
.slogan { margin: 14px 0 10px; font-size: 14px; font-weight: 600; color: #fde68a; letter-spacing: .5px; }
.dir-pills { display: flex; flex-wrap: wrap; gap: 6px; }
.dir-pills span { font-size: 11.5px; padding: 3px 10px; border-radius: 99px; background: rgba(255,255,255,.14); color: #fff; font-weight: 500; }
.lead { font-size: 14px; line-height: 1.75; color: var(--ios-text); text-align: justify; border-left: 3.5px solid #c81e1e; }
.pillars { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; padding: 0 14px; }
.p-card { margin: 0 !important; padding: 12px; display: flex; flex-direction: column; gap: 6px; }
.p-hd { display: flex; align-items: center; gap: 6px; font-size: 14px; }
.p-no { font-size: 11px; font-weight: 800; color: #fef3c7; background: linear-gradient(135deg, #c81e1e, #991b1b); padding: 1px 6px; border-radius: 6px; }
.p-card p { margin: 0; font-size: 12px; line-height: 1.55; color: var(--ios-text-2); }
.values { display: grid; grid-template-columns: repeat(4, 1fr); padding: 14px 6px; text-align: center; }
.val-it { display: flex; flex-direction: column; align-items: center; gap: 5px; font-size: 12.5px; }
.full-text { line-height: 1.8; font-size: 13.5px; color: var(--ios-text); }
.ft-h { margin: 14px 0 6px; font-size: 15.5px; font-weight: 800; color: #991b1b; }
:global(html.dark) .ft-h { color: #fca5a5; }
.ft-h2 { margin: 10px 0 4px; font-size: 14px; font-weight: 700; }
.ft-p { margin: 0 0 8px; text-align: justify; color: var(--ios-text-2); }
.op-foot { text-align: center; padding: 20px 16px 8px; display: flex; flex-direction: column; gap: 3px; font-size: 12px; color: var(--ios-text-3); }
.op-foot b { font-size: 13.5px; color: var(--ios-text); }
.bottom-bar.dual { display: flex; gap: 10px; }
</style>
