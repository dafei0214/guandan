<template>
  <div class="page no-tab">
    <NavBar title="成长档案与年度战报">
      <template #right><span class="nav-act" @click="generatePoster(false)">战报海报</span></template>
    </NavBar>

    <van-pull-refresh v-model="refreshing" @refresh="load">
      <template v-if="d">
        <div class="hero-card">
          <div class="h-top">
            <div class="av" :style="{ background: RANK_COLORS[sum.rankLevel] }">{{ (m.nickname || '牌').slice(0, 1) }}</div>
            <div class="info">
              <div class="nm">{{ m.nickname }}</div>
              <div class="sub">{{ sum.year }} 年度竞技档案 · 击败 {{ sum.beatPct }}% 同城牌友</div>
            </div>
            <span class="rk-pill">{{ RANKS[sum.rankLevel] || '新手' }}</span>
          </div>
          <div class="h-grid">
            <div><b>{{ sum.totalPoints }}</b><span>当前积分</span></div>
            <div><b>{{ sum.eventCount }}</b><span>完赛场次</span></div>
            <div><b>{{ sum.awardCount }}</b><span>荣誉证书</span></div>
            <div><b>{{ sum.bestRank ? '第' + sum.bestRank : '-' }}</b><span>最佳名次</span></div>
          </div>
          <div class="h-actions">
            <button class="gold-btn" :disabled="rendering" @click="generatePoster(true)">下载 {{ sum.year }} 年度战报 PNG</button>
            <button class="ghost-btn" @click="generatePoster(false)">预览分享</button>
          </div>
        </div>

        <div class="section-title">积分成长曲线 <span class="caption">共 {{ curve.length }} 个节点</span></div>
        <div class="card card-pad">
          <svg class="chart" :viewBox="`0 0 ${CW} ${CH}`" preserveAspectRatio="none">
            <defs>
              <linearGradient id="ptsArea" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stop-color="#ff3b30" stop-opacity="0.28" />
                <stop offset="100%" stop-color="#ff3b30" stop-opacity="0.01" />
              </linearGradient>
            </defs>
            <line v-for="y in [22, 68, 114]" :key="y" x1="20" :y1="y" :x2="CW - 20" :y2="y" stroke="var(--ios-sep)" stroke-dasharray="3 3" />
            <path v-if="areaPath" :d="areaPath" fill="url(#ptsArea)" />
            <path v-if="linePath" :d="linePath" fill="none" stroke="var(--ios-red)" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round" />
            <g v-for="(p, i) in svgPts" :key="i">
              <circle :cx="p.x" :cy="p.y" r="4" fill="var(--ios-card)" stroke="var(--ios-red)" stroke-width="2.2" />
              <text :x="p.x" :y="Math.max(13, p.y - 8)" text-anchor="middle" class="svg-val">{{ p.points }}</text>
              <text :x="p.x" :y="CH - 4" text-anchor="middle" class="svg-lbl">{{ p.label }}</text>
            </g>
          </svg>
        </div>

        <template v-if="d.awards?.length">
          <div class="section-title">荣誉证书柜（{{ d.awards.length }}）</div>
          <div class="hscroll">
            <div v-for="a in d.awards" :key="a.id" class="cert-mini" @click="$router.push(`/event/${a.eventId}/cert/${a.id}`)">
              <div class="cm-tag">CERT · 第 {{ a.ranking }} 名</div>
              <div class="cm-title">{{ a.awardTitle }}</div>
              <div class="cm-ev ellipsis">{{ a.eventName }}</div>
              <div class="cm-foot"><span>{{ a.certNo }}</span><span>查看海报 ›</span></div>
            </div>
          </div>
        </template>

        <template v-if="d.eventFootprint?.length">
          <div class="section-title">赛事足迹（{{ d.eventFootprint.length }}）</div>
          <div class="card">
            <div v-for="s in d.eventFootprint" :key="s.id" class="row" @click="$router.push('/event/' + s.eventId)">
              <span class="rk-box" :class="'r' + s.ranking">{{ s.ranking || '-' }}</span>
              <div class="main">
                <div class="t ellipsis">{{ s.eventName }}</div>
                <div class="footnote">{{ fmt(s.createTime, 'YYYY-MM-DD') }} · {{ s.remark || '正式积分赛' }}</div>
              </div>
              <b class="pt">+{{ s.points }}</b>
            </div>
          </div>
        </template>

        <template v-if="d.courses?.length">
          <div class="section-title">认证学习记录（{{ d.courses.length }}）</div>
          <van-cell-group inset>
            <van-cell v-for="c in d.courses" :key="c.id" :title="c.name" :label="`${c.teacher || '认证讲师'} · ${c.hours || 0} 课时`" :value="c.certificate || '已修读'" is-link :to="'/course/' + c.id" />
          </van-cell-group>
        </template>

        <div class="section-title">成长时间轴</div>
        <div v-if="d.timeline?.length" class="card card-pad">
          <div v-for="g in d.timeline" :key="g.id" class="tl-item">
            <span class="tl-dot" :class="'et-' + g.eventType" />
            <div class="tl-body">
              <div class="tl-head">
                <b>{{ g.title }}</b>
                <span class="footnote">{{ fmt(g.happenTime, 'YYYY-MM-DD') }}</span>
              </div>
              <div class="caption">{{ g.subtitle }}</div>
              <div class="footnote">当时段位：{{ RANKS[g.rankLevel] || '新手' }} · 积分快照 {{ g.pointsSnapshot ?? 0 }}</div>
            </div>
          </div>
        </div>
        <van-empty v-else image-size="68" description="参加赛事、课程或升级段位后将自动记录里程碑" />
      </template>
    </van-pull-refresh>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { showImagePreview, showSuccessToast } from 'vant'
import { get } from '@/api/request'
import { fmt, RANKS, RANK_COLORS } from '@/utils'
import NavBar from '@/components/NavBar.vue'

const CW = 340, CH = 148
const d = ref(null), refreshing = ref(false), rendering = ref(false)
const m = computed(() => d.value?.member || {})
const sum = computed(() => d.value?.summary || {})
const curve = computed(() => d.value?.curve || [])

const svgPts = computed(() => {
  const arr = curve.value
  if (!arr.length) return []
  const vals = arr.map(x => Number(x.points || 0))
  const min = Math.min(...vals), max = Math.max(...vals)
  const span = Math.max(1, max - min)
  const padX = 28, padTop = 26, usableH = 88
  return arr.map((x, i) => ({
    ...x,
    x: arr.length === 1 ? CW / 2 : padX + ((CW - padX * 2) * i) / (arr.length - 1),
    y: padTop + usableH - ((Number(x.points || 0) - min) / span) * usableH
  }))
})

const linePath = computed(() => svgPts.value.map((p, i) => `${i === 0 ? 'M' : 'L'}${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(' '))
const areaPath = computed(() => {
  const pts = svgPts.value
  if (pts.length < 2) return ''
  return `${linePath.value} L${pts[pts.length - 1].x.toFixed(1)},124 L${pts[0].x.toFixed(1)},124 Z`
})

async function load() {
  try { d.value = (await get('/app/v25/my/growth')).data } finally { refreshing.value = false }
}

async function generatePoster(download) {
  if (!d.value) return
  rendering.value = true
  try {
    const W = 1080, H = 1560
    const canvas = document.createElement('canvas')
    canvas.width = W; canvas.height = H
    const ctx = canvas.getContext('2d')

    const bg = ctx.createLinearGradient(0, 0, W, H)
    bg.addColorStop(0, '#14151c'); bg.addColorStop(0.55, '#1d1822'); bg.addColorStop(1, '#2a1612')
    ctx.fillStyle = bg; ctx.fillRect(0, 0, W, H)

    const glow = ctx.createRadialGradient(840, 260, 20, 840, 260, 480)
    glow.addColorStop(0, 'rgba(255,59,48,0.28)'); glow.addColorStop(1, 'rgba(255,59,48,0)')
    ctx.fillStyle = glow; ctx.fillRect(0, 0, W, H)

    ctx.fillStyle = '#f5d9a8'; ctx.font = '600 30px "PingFang SC", sans-serif'
    ctx.fillText(`SHANCHENG YUEGUAN · ${sum.value.year} 年度竞技战报`, 76, 128)
    ctx.fillStyle = '#ffffff'; ctx.font = '700 72px "PingFang SC", sans-serif'
    ctx.fillText(m.value.nickname || '山城约掼选手', 76, 232)
    ctx.fillStyle = '#d1d1d6'; ctx.font = '500 32px "PingFang SC", sans-serif'
    ctx.fillText(`当前段位：${RANKS[sum.value.rankLevel] || '新手'}  ·  超越 ${sum.value.beatPct}% 平台牌友`, 76, 294)

    const cards = [
      ['累计竞技积分', String(sum.value.totalPoints)],
      ['正式完赛场次', String(sum.value.eventCount) + ' 场'],
      ['电子荣誉证书', String(sum.value.awardCount) + ' 张'],
      ['历史最佳名次', sum.value.bestRank ? `第 ${sum.value.bestRank} 名` : '待解锁']
    ]
    cards.forEach(([k, v], i) => {
      const col = i % 2, row = Math.floor(i / 2)
      const cx = 76 + col * 476, cy = 370 + row * 190
      ctx.fillStyle = 'rgba(255,255,255,0.07)'
      ctx.beginPath(); ctx.roundRect(cx, cy, 452, 162, 26); ctx.fill()
      ctx.strokeStyle = 'rgba(245,217,168,0.25)'; ctx.lineWidth = 1.5; ctx.stroke()
      ctx.fillStyle = '#a2a2aa'; ctx.font = '400 28px "PingFang SC", sans-serif'; ctx.fillText(k, cx + 36, cy + 62)
      ctx.fillStyle = '#f5d9a8'; ctx.font = '700 54px "PingFang SC", sans-serif'; ctx.fillText(v, cx + 36, cy + 128)
    })

    // 绘制积分成长曲线
    ctx.fillStyle = 'rgba(255,255,255,0.05)'
    ctx.beginPath(); ctx.roundRect(76, 785, W - 152, 340, 28); ctx.fill()
    ctx.fillStyle = '#ffffff'; ctx.font = '600 32px "PingFang SC", sans-serif'
    ctx.fillText('积分成长轨迹', 114, 845)
    const arr = curve.value
    if (arr.length >= 2) {
      const vals = arr.map(x => Number(x.points || 0))
      const min = Math.min(...vals), max = Math.max(...vals), span = Math.max(1, max - min)
      const sx = 130, ex = W - 130, sy = 895, ey = 1055
      ctx.beginPath()
      arr.forEach((pt, i) => {
        const px = sx + ((ex - sx) * i) / (arr.length - 1)
        const py = ey - ((Number(pt.points || 0) - min) / span) * (ey - sy)
        i === 0 ? ctx.moveTo(px, py) : ctx.lineTo(px, py)
      })
      ctx.strokeStyle = '#ff453a'; ctx.lineWidth = 6; ctx.stroke()
      arr.forEach((pt, i) => {
        const px = sx + ((ex - sx) * i) / (arr.length - 1)
        const py = ey - ((Number(pt.points || 0) - min) / span) * (ey - sy)
        ctx.fillStyle = '#f5d9a8'; ctx.beginPath(); ctx.arc(px, py, 9, 0, Math.PI * 2); ctx.fill()
        ctx.fillStyle = '#aeaeb2'; ctx.font = '400 22px "PingFang SC", sans-serif'; ctx.textAlign = 'center'
        ctx.fillText(pt.label, px, 1094)
      })
      ctx.textAlign = 'left'
    }

    // 代表荣誉
    ctx.fillStyle = '#f5d9a8'; ctx.font = '600 32px "PingFang SC", sans-serif'
    ctx.fillText('高光时刻', 76, 1196)
    const highlights = (d.value.timeline || []).slice(0, 3)
    if (highlights.length) {
      highlights.forEach((g, i) => {
        const hy = 1255 + i * 62
        ctx.fillStyle = '#ff453a'; ctx.beginPath(); ctx.arc(92, hy - 10, 7, 0, Math.PI * 2); ctx.fill()
        ctx.fillStyle = '#e5e5ea'; ctx.font = '400 28px "PingFang SC", sans-serif'
        ctx.fillText(`${fmt(g.happenTime, 'YYYY/M/D')}  ${(g.title || '').slice(0, 26)}`, 118, hy)
      })
    } else {
      ctx.fillStyle = '#98989f'; ctx.font = '400 28px "PingFang SC", sans-serif'
      ctx.fillText('新赛季已开启，期待在山城约掼赛场斩获首座荣誉！', 76, 1255)
    }

    ctx.fillStyle = '#7c7c84'; ctx.font = '400 24px "PingFang SC", sans-serif'
    ctx.fillText('山城约掼 · 倡导健康绿色智力竞技 · 纯积分段位服务', 76, 1485)

    const url = canvas.toDataURL('image/png')
    if (download) {
      const a = document.createElement('a')
      a.href = url; a.download = `年度战报-${sum.value.year}-${m.value.nickname || 'player'}.png`; a.click()
      showSuccessToast('年度战报海报已下载')
    } else {
      showImagePreview({ images: [url], closeable: true })
    }
  } finally { rendering.value = false }
}

onMounted(load)
</script>
<style scoped>
.nav-act { font-size: 14px; font-weight: 600; color: var(--ios-red); }
.hero-card {
  margin: 12px 16px 0; border-radius: 18px; padding: 18px;
  background: linear-gradient(135deg, #211f28, #141418 60%, #2d1b14); color: #fff;
  box-shadow: 0 12px 28px rgba(0,0,0,.22);
}
.h-top { display: flex; align-items: center; gap: 12px; }
.av { width: 52px; height: 52px; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 22px; font-weight: 700; flex-shrink: 0; }
.info { flex: 1; min-width: 0; }
.nm { font-size: 20px; font-weight: 700; }
.sub { font-size: 12px; color: #c8c8cc; margin-top: 2px; }
.rk-pill { padding: 4px 12px; border-radius: 999px; background: rgba(245,217,168,.2); color: #f5d9a8; border: 1px solid rgba(245,217,168,.4); font-size: 12px; font-weight: 700; }
.h-grid { display: grid; grid-template-columns: repeat(4, 1fr); margin: 16px 0 14px; text-align: center; }
.h-grid b { display: block; font-size: 20px; color: #f5d9a8; font-variant-numeric: tabular-nums; }
.h-grid span { font-size: 11px; color: #aeaeb2; }
.h-actions { display: flex; gap: 10px; }
.gold-btn { flex: 1; border: none; border-radius: 999px; padding: 9px 14px; background: linear-gradient(120deg, #f5d9a8, #d4a35a); color: #2d1e07; font-weight: 700; font-size: 13px; cursor: pointer; }
.ghost-btn { border: 1px solid rgba(245,217,168,.45); background: transparent; color: #f5d9a8; border-radius: 999px; padding: 9px 14px; font-size: 13px; cursor: pointer; }
.chart { width: 100%; height: 152px; display: block; }
.svg-val { font-size: 10px; fill: var(--ios-text); font-weight: 600; }
.svg-lbl { font-size: 10px; fill: var(--ios-text-3); }
.hscroll { display: flex; gap: 12px; overflow-x: auto; padding: 0 16px 4px; scrollbar-width: none; }
.hscroll::-webkit-scrollbar { display: none; }
.cert-mini {
  flex: 0 0 68%; border-radius: 14px; padding: 14px; color: #f5f5f7;
  background: linear-gradient(135deg, #25222b, #141317); border: 1px solid rgba(212,163,90,.45);
}
.cm-tag { font-size: 10px; letter-spacing: 1px; color: #d4a35a; font-weight: 600; }
.cm-title { font-size: 18px; font-weight: 700; color: #fae8c2; margin: 6px 0 4px; }
.cm-ev { font-size: 12px; color: #d1d1d6; }
.cm-foot { display: flex; justify-content: space-between; font-size: 11px; color: #98989f; margin-top: 10px; }
.row { display: flex; align-items: center; gap: 12px; padding: 11px 16px; position: relative; }
.row + .row::before { content: ''; position: absolute; top: 0; left: 52px; right: 0; border-top: .5px solid var(--ios-sep); }
.rk-box { width: 26px; height: 26px; border-radius: 7px; background: var(--ios-fill); font-weight: 700; font-size: 13px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.rk-box.r1 { background: #ffd60a; color: #5c4200; } .rk-box.r2 { background: #d1d1d6; color: #3a3a3c; } .rk-box.r3 { background: #d0a067; color: #fff; }
.main { flex: 1; min-width: 0; } .t { font-weight: 600; }
.pt { color: var(--ios-red); font-variant-numeric: tabular-nums; }
.tl-item { display: flex; gap: 12px; position: relative; padding-bottom: 14px; }
.tl-item:last-child { padding-bottom: 0; }
.tl-item:not(:last-child)::before { content: ''; position: absolute; left: 5px; top: 14px; bottom: 0; width: 1px; background: var(--ios-sep); }
.tl-dot { width: 11px; height: 11px; border-radius: 50%; background: var(--ios-red); margin-top: 5px; flex-shrink: 0; }
.tl-dot.et-2 { background: var(--ios-orange); } .tl-dot.et-3 { background: var(--ios-blue); } .tl-dot.et-4 { background: var(--ios-green); }
.tl-body { flex: 1; min-width: 0; }
.tl-head { display: flex; justify-content: space-between; align-items: baseline; gap: 8px; }
</style>
