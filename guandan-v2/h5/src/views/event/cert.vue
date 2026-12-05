<template>
  <div class="page no-tab">
    <NavBar title="电子荣誉证书" />
    <div v-if="a" class="wrap">
      <div class="cert-card">
        <div class="frame-inner">
          <div class="brand"><img src="/logo-dark.png" alt="山城约掼" style="width:20px;height:20px;border-radius:5px;vertical-align:-4px;margin-right:6px" />SHANCHENG YUEGUAN · 官方荣誉认证</div>
          <div class="cn-title">荣誉证书</div>
          <div class="en-sub">CERTIFICATE OF HONOR</div>
          <div class="divider" />
          <div class="holder">{{ a.memberName || '参赛选手' }}</div>
          <div v-if="a.teamName" class="team">代表队伍：{{ a.teamName }}</div>
          <p class="desc">
            在 <b>「{{ a.eventName || '山城约掼官方竞技赛事' }}」</b> 中表现卓越、技艺精湛，经裁判组正式核验，特授予：
          </p>
          <div class="award-pill">{{ a.awardTitle }}</div>
          <div class="metrics">
            <div><small>最终名次</small><b>第 {{ a.ranking }} 名</b></div>
            <div><small>竞技积分</small><b>+{{ a.pointsAwarded || 0 }}</b></div>
            <div><small>比赛场地</small><b>{{ a.baseName || '官方基地' }}</b></div>
          </div>
          <div class="remark">{{ a.remark || '纯绿色智力竞技赛事荣誉凭证' }}</div>
          <div class="cert-foot">
            <div>
              <div class="meta-line">证书编号：{{ a.certNo }}</div>
              <div class="meta-line">颁发日期：{{ fmt(a.issueTime, 'YYYY年M月D日') }}</div>
            </div>
            <div class="seal">山城约掼<br />赛事组委会</div>
          </div>
        </div>
      </div>

      <div class="actions">
        <van-button round block type="primary" icon="down" :loading="rendering" @click="exportPoster(true)">保存高清荣誉海报（PNG）</van-button>
        <van-button round block plain type="primary" icon="eye-o" @click="exportPoster(false)">预览长按分享图片</van-button>
        <van-button round block plain icon="description" @click="copyCertNo">复制证书编号 {{ a.certNo }}</van-button>
      </div>
      <p class="footnote tip">本证书由山城约掼竞技平台电子签发，仅用于绿色智力竞技荣誉与积分段位证明。</p>
    </div>
    <van-empty v-else-if="loaded" description="未找到该荣誉证书" />
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { showImagePreview, showSuccessToast, showToast } from 'vant'
import { get } from '@/api/request'
import { fmt } from '@/utils'
import NavBar from '@/components/NavBar.vue'

const route = useRoute()
const a = ref(null)
const loaded = ref(false)
const rendering = ref(false)

async function load() {
  try {
    a.value = (await get('/app/v25/awards/' + route.params.awardId)).data
  } finally { loaded.value = true }
}

function wrapText(ctx, text, x, y, maxW, lineH) {
  let line = '', cy = y
  for (const ch of String(text || '')) {
    const test = line + ch
    if (ctx.measureText(test).width > maxW && line) {
      ctx.fillText(line, x, cy)
      line = ch; cy += lineH
    } else line = test
  }
  if (line) ctx.fillText(line, x, cy)
  return cy
}

async function exportPoster(download) {
  if (!a.value) return
  rendering.value = true
  try {
    const W = 1080, H = 1520
    const canvas = document.createElement('canvas')
    canvas.width = W; canvas.height = H
    const ctx = canvas.getContext('2d')

    const bg = ctx.createLinearGradient(0, 0, W, H)
    bg.addColorStop(0, '#1e1d24')
    bg.addColorStop(0.5, '#121216')
    bg.addColorStop(1, '#241e14')
    ctx.fillStyle = bg
    ctx.fillRect(0, 0, W, H)

    const glow = ctx.createRadialGradient(W / 2, 420, 40, W / 2, 420, 560)
    glow.addColorStop(0, 'rgba(245, 217, 168, 0.22)')
    glow.addColorStop(1, 'rgba(245, 217, 168, 0)')
    ctx.fillStyle = glow
    ctx.fillRect(0, 0, W, H)

    ctx.strokeStyle = '#d4a35a'; ctx.lineWidth = 4
    ctx.strokeRect(48, 48, W - 96, H - 96)
    ctx.strokeStyle = 'rgba(245, 217, 168, 0.45)'; ctx.lineWidth = 1.5
    ctx.strokeRect(66, 66, W - 132, H - 132)

    ctx.textAlign = 'center'
    ctx.fillStyle = '#c8a66a'
    ctx.font = '600 28px "PingFang SC", "Microsoft YaHei", sans-serif'
    ctx.fillText('SHANCHENG YUEGUAN · 官方荣誉认证', W / 2, 165)

    const goldGrad = ctx.createLinearGradient(300, 220, 780, 320)
    goldGrad.addColorStop(0, '#f8e6be'); goldGrad.addColorStop(0.5, '#d4a35a'); goldGrad.addColorStop(1, '#f5d9a8')
    ctx.fillStyle = goldGrad
    ctx.font = '700 84px "PingFang SC", "Microsoft YaHei", serif'
    ctx.fillText('荣 誉 证 书', W / 2, 290)

    ctx.fillStyle = 'rgba(245, 217, 168, 0.65)'
    ctx.font = '500 24px -apple-system, sans-serif'
    ctx.fillText('CERTIFICATE OF HONOR', W / 2, 345)

    ctx.fillStyle = '#d4a35a'
    ctx.fillRect(W / 2 - 140, 385, 280, 3)

    ctx.fillStyle = '#ffffff'
    ctx.font = '700 68px "PingFang SC", "Microsoft YaHei", sans-serif'
    ctx.fillText(a.value.memberName || '参赛选手', W / 2, 515)

    if (a.value.teamName) {
      ctx.fillStyle = '#c8c8cc'
      ctx.font = '400 28px "PingFang SC", sans-serif'
      ctx.fillText('代表队伍：' + a.value.teamName, W / 2, 568)
    }

    ctx.fillStyle = '#d8d8dc'
    ctx.font = '400 32px "PingFang SC", "Microsoft YaHei", sans-serif'
    wrapText(ctx, `在「${a.value.eventName || '山城约掼官方竞技赛事'}」中表现卓越、技艺精湛，经裁判组正式核验，特授予：`, W / 2, 660, 780, 52)

    const pillW = 600, pillH = 112, px = (W - pillW) / 2, py = 785
    ctx.fillStyle = 'rgba(212, 163, 90, 0.22)'
    ctx.beginPath(); ctx.roundRect(px, py, pillW, pillH, 56); ctx.fill()
    ctx.strokeStyle = '#f5d9a8'; ctx.lineWidth = 2.5; ctx.stroke()
    ctx.fillStyle = '#f8e6be'
    ctx.font = '700 48px "PingFang SC", "Microsoft YaHei", sans-serif'
    ctx.fillText(String(a.value.awardTitle || '优胜奖'), W / 2, py + 74)

    const stats = [
      ['最终名次', `第 ${a.value.ranking} 名`],
      ['竞技积分', `+${a.value.pointsAwarded || 0}`],
      ['比赛场地', (a.value.baseName || '官方基地').slice(0, 8)]
    ]
    ctx.fillStyle = 'rgba(255,255,255,0.05)'
    ctx.beginPath(); ctx.roundRect(120, 965, W - 240, 150, 24); ctx.fill()
    stats.forEach(([k, v], i) => {
      const cx = 120 + ((W - 240) / 3) * (i + 0.5)
      ctx.fillStyle = '#9e9ea6'; ctx.font = '400 24px "PingFang SC", sans-serif'; ctx.fillText(k, cx, 1020)
      ctx.fillStyle = '#f5d9a8'; ctx.font = '700 36px "PingFang SC", sans-serif'; ctx.fillText(v, cx, 1078)
    })

    ctx.fillStyle = '#8e8e93'; ctx.font = '400 24px "PingFang SC", sans-serif'
    wrapText(ctx, a.value.remark || '纯绿色智力竞技赛事荣誉凭证', W / 2, 1185, 760, 38)

    ctx.textAlign = 'left'
    ctx.fillStyle = '#b4b4bc'; ctx.font = '400 25px "PingFang SC", sans-serif'
    ctx.fillText('证书编号：' + (a.value.certNo || ''), 120, 1340)
    ctx.fillText('颁发日期：' + fmt(a.value.issueTime, 'YYYY年M月D日'), 120, 1384)
    ctx.fillStyle = '#7c7c84'; ctx.font = '400 21px "PingFang SC", sans-serif'
    ctx.fillText('倡导健康竞技 · 纯积分段位评定', 120, 1425)

    // 官方印章
    ctx.save()
    ctx.translate(875, 1365)
    ctx.rotate(-0.18)
    ctx.strokeStyle = 'rgba(255, 69, 58, 0.85)'; ctx.lineWidth = 4
    ctx.beginPath(); ctx.arc(0, 0, 74, 0, Math.PI * 2); ctx.stroke()
    ctx.lineWidth = 1.5; ctx.beginPath(); ctx.arc(0, 0, 64, 0, Math.PI * 2); ctx.stroke()
    ctx.fillStyle = 'rgba(255, 69, 58, 0.9)'; ctx.textAlign = 'center'
    ctx.font = '700 22px "PingFang SC", sans-serif'
    ctx.fillText('山城约掼', 0, -4)
    ctx.font = '600 18px "PingFang SC", sans-serif'
    ctx.fillText('赛事组委会', 0, 24)
    ctx.restore()

    const url = canvas.toDataURL('image/png')
    if (download) {
      const link = document.createElement('a')
      link.href = url
      link.download = `荣誉证书-${a.value.certNo || a.value.id}.png`
      link.click()
      showSuccessToast('高清海报已开始下载')
    } else {
      showImagePreview({ images: [url], closeable: true })
    }
  } finally { rendering.value = false }
}

async function copyCertNo() {
  try { await navigator.clipboard.writeText(a.value.certNo) } catch { /* ignore */ }
  showToast('证书编号已复制')
}

onMounted(load)
</script>
<style scoped>
.wrap { padding: 16px; }
.cert-card {
  background: linear-gradient(145deg, #211f26, #111115 55%, #261f14);
  border-radius: 20px; padding: 14px; color: #f5f5f7;
  box-shadow: 0 18px 40px rgba(0, 0, 0, 0.28);
}
.frame-inner {
  border: 1.5px solid #d4a35a; border-radius: 14px; padding: 26px 20px 22px; text-align: center;
  position: relative; box-shadow: inset 0 0 0 4px rgba(245, 217, 168, 0.08);
}
.brand { font-size: 11px; letter-spacing: 2px; color: #c8a66a; font-weight: 600; }
.cn-title {
  margin-top: 10px; font-size: 32px; font-weight: 700; letter-spacing: 8px;
  background: linear-gradient(120deg, #fae8c2, #d4a35a, #f5d9a8); -webkit-background-clip: text; color: transparent;
}
.en-sub { font-size: 10px; letter-spacing: 2.5px; color: rgba(245, 217, 168, 0.6); margin-top: 2px; }
.divider { width: 88px; height: 2px; background: #d4a35a; margin: 16px auto; }
.holder { font-size: 28px; font-weight: 700; color: #fff; }
.team { font-size: 13px; color: #c8c8cc; margin-top: 4px; }
.desc { margin: 14px 4px; font-size: 14px; line-height: 1.7; color: #d8d8dc; }
.desc b { color: #f5d9a8; }
.award-pill {
  display: inline-block; padding: 10px 26px; border-radius: 999px; margin: 6px 0 18px;
  background: rgba(212, 163, 90, 0.22); border: 1.2px solid #f5d9a8;
  color: #fae8c2; font-size: 20px; font-weight: 700;
}
.metrics {
  display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px;
  background: rgba(255, 255, 255, 0.06); border-radius: 12px; padding: 12px 6px;
}
.metrics small { display: block; font-size: 11px; color: #9e9ea6; margin-bottom: 3px; }
.metrics b { font-size: 14px; color: #f5d9a8; }
.remark { font-size: 12px; color: #8e8e93; margin: 14px 0 18px; line-height: 1.5; }
.cert-foot { display: flex; align-items: center; justify-content: space-between; text-align: left; border-top: .5px solid rgba(245,217,168,.2); padding-top: 14px; }
.meta-line { font-size: 11px; color: #b4b4bc; line-height: 1.7; font-variant-numeric: tabular-nums; }
.seal {
  width: 66px; height: 66px; border-radius: 50%; border: 2px solid rgba(255, 69, 58, 0.85);
  color: rgba(255, 69, 58, 0.9); font-size: 10px; font-weight: 700; line-height: 1.3;
  display: flex; align-items: center; justify-content: center; text-align: center;
  transform: rotate(-12deg); flex-shrink: 0;
}
.actions { display: flex; flex-direction: column; gap: 10px; margin-top: 18px; }
.tip { text-align: center; margin: 14px 12px 0; }
</style>
