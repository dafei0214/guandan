<template>
  <div class="page no-tab">
    <NavBar title="推广中心" />
    <template v-if="c">
      <div class="hero">
        <div class="h-top">
          <div>
            <div class="h-tag">{{ c.agent ? (c.agent.level === 1 ? '一级城市代理 · ' + c.agent.city : '二级推广代理 · ' + c.agent.city) : '会员推广官 · 两级封顶' }}</div>
            <div class="h-code" @click="copyCode">推广码 <b>{{ c.inviteCode }}</b> <van-icon name="description" size="15" /></div>
          </div>
          <van-button v-if="c.agent" size="small" round class="ws-btn" @click="$router.push('/mine/agent')">代理工作台 ›</van-button>
          <van-button v-else size="small" round class="ws-btn" @click="$router.push('/mine/agent-apply')">
            {{ c.latestApply?.auditStatus === 0 ? '审核中 ›' : '申请代理 ›' }}
          </van-button>
        </div>
        <div class="h-kpis">
          <div><b>{{ c.todayInvite }}</b><span>今日邀请</span></div>
          <div><b>{{ c.monthInvite }}</b><span>本月邀请</span></div>
          <div><b>{{ c.pendingBeans }}</b><span>待入账掼豆</span></div>
          <div><b>{{ c.settledBeans }}</b><span>已入账掼豆</span></div>
        </div>
      </div>

      <van-tabs v-model:active="tab" sticky offset-top="46" color="var(--ios-red)" title-active-color="var(--ios-red)">
        <van-tab title="海报与链接" name="poster">
          <div class="themes">
            <span v-for="(th, i) in THEMES" :key="th.name" class="tpill" :class="{ on: themeIdx === i }" @click="switchTheme(i)">{{ th.name }}</span>
          </div>
          <div class="poster-wrap">
            <img v-if="poster" :src="poster" class="poster" alt="推广海报" />
            <van-loading v-else />
          </div>
          <p class="footnote" style="text-align:center;margin:8px 0 10px">长按海报保存至相册，扫码自动记录 7 天归因</p>
          <div class="acts">
            <van-button round plain type="primary" icon="photo-o" @click="save">保存海报</van-button>
            <van-button round type="primary" icon="link-o" @click="copyLink">复制推广链接</van-button>
          </div>
          <div class="card card-pad mini-tip">
            <van-icon name="gold-coin" color="#ff9500" size="18" />
            <span class="caption">奖励统一发放至 <b>掼豆</b> 账户（当前 {{ c.beans }} 豆），可前往 <a class="lnk" @click="$router.push('/mine/tasks')">签到与掼豆</a> 兑换免费畅玩券；不影响段位积分，不可提现。</span>
          </div>
        </van-tab>

        <van-tab :title="`我的团队(${c.totalTeam})`" name="team">
          <div style="height:10px" />
          <van-pull-refresh v-model="teamL.state.refreshing" @refresh="teamL.onRefresh">
            <van-list v-model:loading="teamL.state.loading" :finished="teamL.state.finished" finished-text="没有更多记录了" @load="teamL.onLoad">
              <div class="card">
                <div v-for="r in teamL.list.value" :key="r.id" class="trow">
                  <div class="tmain">
                    <div class="tn">{{ r.memberName || '掼友' }} <span class="footnote">{{ r.maskedPhone }}</span></div>
                    <div class="footnote">绑定 {{ fmt(r.bindTime, 'YYYY-MM-DD') }}<template v-if="r.channelCode"> · 渠道 {{ r.channelCode }}</template></div>
                  </div>
                  <span class="chip" :class="r.firstOrderDone === 1 ? 'green' : 'gray'">{{ r.firstOrderDone === 1 ? '已首单' : '未首单' }}</span>
                </div>
                <van-empty v-if="teamL.state.finished && !teamL.list.value.length" description="还没有直推好友，分享海报试试吧" />
              </div>
            </van-list>
          </van-pull-refresh>
        </van-tab>

        <van-tab title="奖励明细" name="rewards">
          <div style="height:10px" />
          <van-pull-refresh v-model="rwL.state.refreshing" @refresh="rwL.onRefresh">
            <van-list v-model:loading="rwL.state.loading" :finished="rwL.state.finished" finished-text="没有更多明细了" @load="rwL.onLoad">
              <div class="card">
                <div v-for="r in rwL.list.value" :key="r.id" class="trow">
                  <div class="tmain">
                    <div class="tn">{{ BIZ[r.bizType] || '推广奖励' }} <span class="footnote">· {{ ROLE[r.roleType] || '' }}</span></div>
                    <div class="footnote">{{ r.sourceName || '好友' }} · {{ r.ruleVersion }} · {{ fmt(r.createTime, 'MM-DD HH:mm') }}</div>
                    <div v-if="r.status === 0 && r.settleTime" class="footnote" style="color:var(--ios-orange)">预计 {{ fmt(r.settleTime, 'MM-DD') }} 自动入账</div>
                    <div v-if="r.status === 2 && r.reverseReason" class="footnote">{{ r.reverseReason }}</div>
                  </div>
                  <div class="rw-r">
                    <b :class="r.status === 2 ? 'rev' : 'plus'">{{ r.status === 2 ? '' : '+' }}{{ r.beans }} 豆</b>
                    <span class="chip" :class="ST[r.status]?.[1]">{{ ST[r.status]?.[0] }}</span>
                  </div>
                </div>
                <van-empty v-if="rwL.state.finished && !rwL.list.value.length" description="暂无推广掼豆记录" />
              </div>
            </van-list>
          </van-pull-refresh>
        </van-tab>

        <van-tab title="奖励规则" name="rule">
          <div style="height:10px" />
          <div class="card card-pad rbox" v-if="c.rule">
            <div class="rt">当前生效版本：{{ c.rule.version }}（{{ c.rule.name }}）</div>
            <div class="rtable">
              <div class="rh"><span>身份</span><span>注册</span><span>首单</span><span>消费比例</span></div>
              <div class="rr"><span>新人本人</span><b>+{{ c.rule.newUserBeans }}豆+券</b><span>—</span><span>—</span></div>
              <div class="rr"><span>直属会员</span><b>+{{ c.rule.memberRegBeans }}豆</b><b>+{{ c.rule.memberFirstBeans }}豆</b><b>{{ c.rule.memberOrderRate }}%</b></div>
              <div class="rr"><span>直属代理</span><b>+{{ c.rule.agentRegBeans }}豆</b><b>+{{ c.rule.agentFirstBeans }}豆</b><b>{{ c.rule.agentOrderRate }}%</b></div>
              <div class="rr"><span>区域代理</span><b>+{{ c.rule.regionRegBeans }}豆</b><b>+{{ c.rule.regionFirstBeans }}豆</b><b>{{ c.rule.regionOrderRate }}%</b></div>
            </div>
            <ul class="rlist">
              <li><b>两级封顶</b>：每笔注册或有效消费最多 2 个受益人（直属推广人 + 链上最近的一个代理），不向三级以上传递。</li>
              <li><b>无入门费</b>：申请成为城市代理或区县推广员完全免费，不按发展代理计酬。</li>
              <li><b>有效消费</b>：单笔实付 ≥ ¥{{ c.minOrder }} 的赛事/商家/开卡/陪打/商城/台费订单计入；<b>储值充值本身不计</b>，消费余额时计入。</li>
              <li><b>上限保护</b>：单笔每人上限 {{ c.orderCap }} 豆；您当前月度上限 {{ c.monthCap }} 豆（本月已获 {{ c.monthBeans }} 豆）；锁客期 {{ c.lockDays }} 天。</li>
              <li><b>入账与退款</b>：注册奖励立即入账；消费奖励满 {{ c.rule.settleDays }} 天且无退款自动入账。发生退款时待入账直接取消，已入账将冲回（余额不足记负数由后续奖励抵扣）。</li>
              <li><b>合规说明</b>：掼豆仅用于平台兑换免费畅玩券等权益，不影响竞技段位排行，不可提现或转赠。</li>
            </ul>
          </div>
        </van-tab>
      </van-tabs>
      <div style="height:24px" />
    </template>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import QRCode from 'qrcode'
import { showToast } from 'vant'
import { get, post } from '@/api/request'
import { useList } from '@/utils/useList'
import { fmt } from '@/utils'
import { visitorKey } from '@/utils/promo'
import NavBar from '@/components/NavBar.vue'

const BIZ = { 1: '注册奖励', 2: '首单奖励', 3: '消费奖励' }
const ROLE = { 1: '新人', 2: '直属会员', 3: '直属代理', 4: '区域代理' }
const ST = { 0: ['待入账', 'orange'], 1: ['已入账', 'green'], 2: ['已冲回', 'gray'] }
const BASE = import.meta.env.BASE_URL || '/h5/'
const THEMES = [
  { name: '经典山城红', c1: '#d91a36', c2: '#7a091b', accent: '#c8102e', title: '山城约掼', sub: '约搭子 · 打比赛 · 冲段位', logo: BASE + 'logo.png' },
  { name: '黑金尊享版', c1: '#232a3d', c2: '#0f131d', accent: '#d4a35a', title: '山城约掼', sub: '官方认证赛事 · 专业竞技馆', logo: BASE + 'logo-dark.png' },
  { name: '山城翡翠版', c1: '#1d976c', c2: '#0f4c3a', accent: '#1d976c', title: '山城约掼', sub: '免实名快捷加入 · 新人送畅玩券', logo: BASE + 'logo.png' }
]

const c = ref(null), tab = ref('poster'), poster = ref(''), themeIdx = ref(0)
const teamL = useList('/app/promo/team', () => ({}), 15)
const rwL = useList('/app/promo/rewards', () => ({}), 15)

const shareLink = () => `${location.origin}${location.pathname}#/promo?c=${c.value.inviteCode}&s=home`

async function draw() {
  if (!c.value) return
  poster.value = ''
  const th = THEMES[themeIdx.value]
  const W = 750, H = 1080, cv = document.createElement('canvas')
  cv.width = W; cv.height = H
  const g = cv.getContext('2d')
  const bg = g.createLinearGradient(0, 0, W, H); bg.addColorStop(0, th.c1); bg.addColorStop(1, th.c2)
  g.fillStyle = bg; g.fillRect(0, 0, W, H)
  g.save(); g.globalAlpha = 0.1; g.fillStyle = '#fff'
  ;[[570, 90, 0.28], [90, 170, -0.22], [610, 500, 0.18]].forEach(([x, y, r]) => { g.save(); g.translate(x, y); g.rotate(r); rr(g, -68, -96, 136, 192, 16); g.fill(); g.restore() })
  g.restore()
  try {
    const lg = await loadImg(th.logo || (BASE + 'logo.png'))
    g.save(); rr(g, (W - 92) / 2, 56, 92, 92, 22); g.clip(); g.drawImage(lg, (W - 92) / 2, 56, 92, 92); g.restore()
    g.strokeStyle = 'rgba(246,213,142,0.75)'; g.lineWidth = 3; rr(g, (W - 92) / 2, 56, 92, 92, 22); g.stroke()
  } catch { /* ignore */ }
  g.fillStyle = '#fff'; g.textAlign = 'center'
  g.font = 'bold 64px -apple-system, "PingFang SC", sans-serif'; g.fillText(th.title, W / 2, 222)
  g.font = '30px -apple-system, "PingFang SC", sans-serif'; g.fillText(th.sub, W / 2, 272)
  g.fillStyle = '#fff'; rr(g, 66, 310, W - 132, 680, 32); g.fill()
  g.fillStyle = '#1c1c1e'; g.font = 'bold 36px -apple-system, "PingFang SC", sans-serif'; g.fillText(`${c.value.nickname} 邀请你加入`, W / 2, 392)
  g.fillStyle = th.accent; g.font = 'bold 28px -apple-system, "PingFang SC", sans-serif'; g.fillText(`注册送新人畅玩券 + ${c.value.rule?.newUserBeans || 20} 掼豆`, W / 2, 444)
  const qr = await QRCode.toDataURL(shareLink(), { margin: 1, width: 350, color: { dark: '#1c1c1e', light: '#ffffff' } })
  const img = await loadImg(qr); g.drawImage(img, (W - 350) / 2, 488, 350, 350)
  g.fillStyle = '#6e6e73'; g.font = '28px -apple-system, "PingFang SC", sans-serif'; g.fillText('微信/浏览器扫码 · 推广码 ' + c.value.inviteCode, W / 2, 898)
  g.font = '23px -apple-system, "PingFang SC", sans-serif'; g.fillText('倡导健康竞技 · 纯积分段位服务', W / 2, 948)
  poster.value = cv.toDataURL('image/png')
}
function rr(g, x, y, w, h, r) { g.beginPath(); g.moveTo(x + r, y); g.arcTo(x + w, y, x + w, y + h, r); g.arcTo(x + w, y + h, x, y + h, r); g.arcTo(x, y + h, x, y, r); g.arcTo(x, y, x + w, y, r); g.closePath() }
const loadImg = src => new Promise((res, rej) => { const i = new Image(); i.crossOrigin = 'anonymous'; i.onload = () => res(i); i.onerror = rej; i.src = src })

function switchTheme(i) { themeIdx.value = i; draw() }
function logShare() {
  post('/app/promo/visit', { promoCode: c.value.inviteCode, visitorKey: visitorKey(), eventType: 'share', scene: 'home' }, { silent: true }).catch(() => {})
}
function save() {
  logShare()
  const a = document.createElement('a'); a.href = poster.value; a.download = `山城约掼推广海报-${c.value.inviteCode}.png`; a.click()
  showToast('海报已生成下载，手机上可长按保存')
}
async function copyCode() {
  try { await navigator.clipboard.writeText(c.value.inviteCode); showToast('推广码已复制：' + c.value.inviteCode) } catch { showToast('推广码：' + c.value.inviteCode) }
}
async function copyLink() {
  logShare()
  const text = `我在山城约掼约搭子打比赛，免实名注册送免费畅玩券和掼豆：${shareLink()}`
  try { await navigator.clipboard.writeText(text); showToast('推广链接已复制') } catch { showToast({ message: text, duration: 5000 }) }
}

onMounted(async () => {
  c.value = (await get('/app/promo/center')).data
  draw()
})
</script>
<style scoped>
.hero { margin: 10px 16px 12px; border-radius: 18px; padding: 16px; color: #fff; background: linear-gradient(135deg,#c8102e,#ff453a 60%,#ff9500); box-shadow: 0 10px 24px rgba(200,16,46,.22); }
.h-top { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.h-tag { font-size: 11px; opacity: .9; background: rgba(255,255,255,.2); padding: 2px 9px; border-radius: 99px; display: inline-block; margin-bottom: 6px; }
.h-code { font-size: 15px; display: flex; align-items: center; gap: 6px; }
.h-code b { font-size: 20px; letter-spacing: 1px; font-family: ui-monospace, monospace; }
.ws-btn { background: #fff; color: #c8102e; border: none; font-weight: 700; flex-shrink: 0; }
.h-kpis { display: grid; grid-template-columns: repeat(4, 1fr); margin-top: 14px; padding-top: 12px; border-top: .5px solid rgba(255,255,255,.26); text-align: center; }
.h-kpis b { display: block; font-size: 20px; font-variant-numeric: tabular-nums; }
.h-kpis span { font-size: 11px; opacity: .88; }
.themes { display: flex; justify-content: center; gap: 8px; padding: 12px 16px 6px; }
.tpill { font-size: 12px; padding: 5px 12px; border-radius: 99px; background: var(--ios-card); color: var(--ios-text-2); border: .5px solid var(--ios-sep); }
.tpill.on { background: var(--ios-red); color: #fff; border-color: var(--ios-red); font-weight: 600; }
.poster-wrap { margin: 8px auto 0; width: 64%; aspect-ratio: 750 / 1080; border-radius: 16px; overflow: hidden; box-shadow: 0 10px 28px rgba(0,0,0,.16); background: var(--ios-card); display: flex; align-items: center; justify-content: center; }
.poster { width: 100%; height: 100%; display: block; }
.acts { display: flex; gap: 10px; padding: 0 16px 12px; }
.acts .van-button { flex: 1; }
.mini-tip { display: flex; gap: 8px; align-items: flex-start; line-height: 1.5; }
.lnk { color: var(--ios-red); font-weight: 600; }
.trow { display: flex; align-items: center; justify-content: space-between; gap: 10px; padding: 12px 16px; position: relative; }
.trow + .trow::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.tmain { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
.tn { font-size: 14px; font-weight: 600; }
.rw-r { display: flex; flex-direction: column; align-items: flex-end; gap: 3px; flex-shrink: 0; }
.plus { color: var(--ios-red); font-size: 15px; font-variant-numeric: tabular-nums; }
.rev { color: var(--ios-text-3); text-decoration: line-through; font-size: 14px; }
.rbox { display: flex; flex-direction: column; gap: 12px; }
.rt { font-size: 14px; font-weight: 700; }
.rtable { border-radius: 10px; overflow: hidden; border: .5px solid var(--ios-sep); font-size: 12px; }
.rh, .rr { display: grid; grid-template-columns: 1.2fr 1fr 1fr 1fr; text-align: center; padding: 8px 4px; align-items: center; }
.rh { background: var(--ios-fill); font-weight: 600; color: var(--ios-text-2); }
.rr { border-top: .5px solid var(--ios-sep); }
.rr b { color: var(--ios-red); }
.rlist { margin: 0; padding-left: 18px; font-size: 13px; line-height: 1.75; color: var(--ios-text-2); }
</style>
