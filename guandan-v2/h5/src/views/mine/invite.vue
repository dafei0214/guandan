<template>
  <div class="page no-tab">
    <NavBar />
    <template v-if="d">
      <div class="poster-wrap"><img v-if="poster" :src="poster" class="poster" alt="邀请海报" /><van-loading v-else class="pl" /></div>
      <p class="footnote" style="text-align:center;margin:6px 0 12px">长按海报保存到相册，分享给好友</p>
      <div class="acts">
        <van-button round plain type="primary" icon="photo-o" @click="save">保存海报</van-button>
        <van-button round type="primary" icon="link-o" @click="copy">复制邀请链接</van-button>
      </div>
      <div class="card stats">
        <div><b>{{ d.count }}</b><span>已邀请好友</span></div>
        <div><b>{{ d.rewardCount }}</b><span>获得免费券</span></div>
        <div @click="copyCode"><b class="code">{{ d.inviteCode }}</b><span>我的邀请码 <van-icon name="description" /> 复制</span></div>
      </div>
      <div class="section-title">活动规则</div>
      <div class="card card-pad caption rule">{{ d.rule }}</div>
      <div class="section-title">邀请记录</div>
      <div class="card">
        <div v-for="r in d.records" :key="r.id" class="row">
          <span class="ellipsis">{{ r.inviteeName }}</span>
          <span class="footnote">{{ fmt(r.createTime) }}</span>
          <span class="chip" :class="r.rewardStatus === 1 ? 'green' : 'orange'">{{ r.rewardStatus === 1 ? '已奖励' : '待发放' }}</span>
        </div>
        <van-empty v-if="!d.records.length" description="还没有邀请记录" />
      </div>
    </template>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import QRCode from 'qrcode'
import { showToast } from 'vant'
import { get } from '@/api/request'
import { fmt } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const d = ref(null), poster = ref('')
const link = () => location.origin + location.pathname + '#/login?invite=' + d.value.inviteCode
async function draw() {
  const W = 750, H = 1100, c = document.createElement('canvas')
  c.width = W; c.height = H
  const g = c.getContext('2d')
  const bg = g.createLinearGradient(0, 0, W, H); bg.addColorStop(0, '#ff5e4d'); bg.addColorStop(1, '#c8102e')
  g.fillStyle = bg; g.fillRect(0, 0, W, H)
  // 装饰牌面
  g.save(); g.globalAlpha = 0.12; g.fillStyle = '#fff'
  ;[[560, 80, 0.3], [80, 160, -0.25], [600, 520, 0.2]].forEach(([x, y, r]) => { g.save(); g.translate(x, y); g.rotate(r); rr(g, -70, -100, 140, 200, 16); g.fill(); g.restore() })
  g.restore()
  g.fillStyle = '#fff'; g.textAlign = 'center'
  g.font = 'bold 76px -apple-system, "PingFang SC", sans-serif'; g.fillText('一起来掼蛋', W / 2, 200)
  g.font = '34px -apple-system, "PingFang SC", sans-serif'; g.fillText('约搭子 · 打比赛 · 冲段位', W / 2, 262)
  g.fillStyle = '#fff'; rr(g, 70, 330, W - 140, 660, 32); g.fill()
  g.fillStyle = '#1c1c1e'; g.font = 'bold 36px -apple-system, "PingFang SC", sans-serif'; g.fillText(`${d.value.nickname} 邀请你加入`, W / 2, 410)
  g.fillStyle = '#ff3b30'; g.font = 'bold 30px -apple-system, "PingFang SC", sans-serif'; g.fillText('注册即得免费畅玩券，双方各得一张', W / 2, 462)
  const qr = await QRCode.toDataURL(link(), { margin: 1, width: 340, color: { dark: '#1c1c1e', light: '#ffffff' } })
  const img = await loadImg(qr); g.drawImage(img, (W - 340) / 2, 500, 340, 340)
  g.fillStyle = '#6e6e73'; g.font = '28px -apple-system, "PingFang SC", sans-serif'; g.fillText('扫码注册 · 邀请码 ' + d.value.inviteCode, W / 2, 900)
  g.font = '24px -apple-system, "PingFang SC", sans-serif'; g.fillText('倡导健康竞技，纯积分段位服务', W / 2, 950)
  poster.value = c.toDataURL('image/png')
}
function rr(g, x, y, w, h, r) { g.beginPath(); g.moveTo(x + r, y); g.arcTo(x + w, y, x + w, y + h, r); g.arcTo(x + w, y + h, x, y + h, r); g.arcTo(x, y + h, x, y, r); g.arcTo(x, y, x + w, y, r); g.closePath() }
const loadImg = src => new Promise(res => { const i = new Image(); i.onload = () => res(i); i.src = src })
function save() { const a = document.createElement('a'); a.href = poster.value; a.download = '掼蛋邀请海报.png'; a.click(); showToast('已保存，手机上可长按海报保存') }
async function copyCode() {
  try { await navigator.clipboard.writeText(d.value.inviteCode); showToast('邀请码已复制，好友注册时填写即可') } catch { showToast({ message: '邀请码：' + d.value.inviteCode, duration: 4000 }) }
}
async function copy() {
  const text = `我在玩掼蛋，约搭子打比赛冲段位，注册双方各得免费券：${link()}`
  try { await navigator.clipboard.writeText(text); showToast('邀请链接已复制') } catch { showToast({ message: text, duration: 5000 }) }
}
onMounted(async () => { d.value = (await get('/app/mine/invite')).data; draw() })
</script>
<style scoped>
.poster-wrap { margin: 12px auto 0; width: 64%; aspect-ratio: 750 / 1100; border-radius: 16px; overflow: hidden; box-shadow: 0 10px 30px rgba(0,0,0,.18); background: var(--ios-card); display: flex; align-items: center; justify-content: center; }
.poster { width: 100%; height: 100%; display: block; }
.acts { display: flex; gap: 12px; padding: 0 16px 14px; } .acts .van-button { flex: 1; }
.stats { display: grid; grid-template-columns: repeat(3, 1fr); padding: 14px 0; }
.stats > div { display: flex; flex-direction: column; align-items: center; gap: 2px; }
.stats > div + div { border-left: .5px solid var(--ios-sep); }
.stats b { font-size: 20px; } .stats b.code { color: var(--ios-red); letter-spacing: 1px; } .stats span { font-size: 12px; color: var(--ios-text-2); }
.rule { line-height: 1.7; white-space: pre-wrap; }
.row { display: flex; align-items: center; gap: 10px; padding: 12px 16px; position: relative; }
.row > :first-child { flex: 1; min-width: 0; }
.row + .row::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
</style>
