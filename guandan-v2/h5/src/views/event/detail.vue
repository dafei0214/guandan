<template>
  <div class="page no-tab">
    <NavBar>
      <template #right>
        <div style="display:flex;align-items:center;gap:14px">
          <van-icon name="photo-o" size="20" color="#c81e1e" @click="makeEventPoster" />
          <van-icon name="share-o" size="20" @click="share" />
        </div>
      </template>
    </NavBar>
    <template v-if="e">
      <img :src="e.cover" class="hero" />
      <div class="head">
        <div class="chips">
          <span class="chip" :class="EVENT_STATUS[e.status][1]">{{ EVENT_STATUS[e.status][0] }}</span>
          <span class="chip blue">{{ dictLabel(dict, 'gd_event_type', e.eventType) }}</span>
          <span v-if="e.eventTag" class="chip" style="background:rgba(185,28,28,.12);color:#991b1b">{{ ({ 1:'新手场', 2:'精英赛', 3:'主题赛', 4:'联谊赛', 5:'企业定制' })[e.eventTag] }}</span>
          <span class="chip" :class="isPaid ? 'red' : 'green'">{{ isPaid ? `报名费 ¥${feeNum.toFixed(2)}` : '免费积分赛' }}</span>
          <span v-if="e.scoringRuleVersion" class="chip orange">{{ e.scoringRuleVersion }}</span>
        </div>
        <h2>{{ e.name }}</h2>
      </div>
      <div v-if="e.currentRound" class="card card-pad live">
        <div style="flex:1;min-width:0" @click="$router.push(`/event/${e.id}/live`)">
          <b>{{ e.status === 1 ? '比赛进行中 · 第 ' + e.currentRound + ' 轮' : '比赛已结束' }}</b>
          <div class="caption">现场对阵、扫码录分与实时榜单</div>
        </div>
        <div class="live-btns">
          <van-button size="small" round plain type="primary" icon="tv-o" @click="$router.push(`/screen/${e.id}`)">大屏</van-button>
          <van-button size="small" round type="primary" icon="bar-chart-o" @click="$router.push(`/event/${e.id}/live`)">{{ e.status === 1 ? '榜单' : '终榜' }}</van-button>
        </div>
      </div>
      <div v-if="mine && teamMode" class="card card-pad team" :class="{ pend: mine.partnerStatus === 1 && mine.role === 'partner' }">
        <div class="tt"><van-icon name="friends" /> <b>{{ mine.teamName || '我的队伍' }}</b><span class="chip" :class="PS[mine.partnerStatus][1]">{{ PS[mine.partnerStatus][0] }}</span></div>
        <div class="caption">队长 {{ mine.leaderName }}<template v-if="mine.partnerId"> · 搭档 {{ mine.partnerName }}</template><template v-else> · 暂无搭档</template></div>
        <div v-if="e.status === 0" class="tops">
          <template v-if="mine.role === 'partner' && mine.partnerStatus === 1">
            <span class="caption">{{ mine.leaderName }} 邀请你作为搭档参赛</span>
            <van-button size="small" round plain @click="respond(false)">婉拒</van-button>
            <van-button size="small" round type="primary" @click="respond(true)">接受组队</van-button>
          </template>
          <van-button v-else-if="mine.role === 'partner' && mine.partnerStatus === 2" size="small" round plain @click="quitTeam">退出组队</van-button>
          <van-button v-else-if="mine.role === 'leader' && (!mine.partnerId || mine.partnerStatus === 3)" size="small" round type="primary" icon="plus" @click="pick.mode = 'invite'; openPick()">邀请牌友当搭档</van-button>
        </div>
      </div>
      <van-cell-group inset>
        <van-cell icon="clock-o" title="比赛时间" :value="fmt(e.startTime, 'M月D日 HH:mm') + ' - ' + fmt(e.endTime, 'HH:mm')" />
        <van-cell icon="underway-o" title="报名截止" :value="friendlyTime(e.signupEndTime)" />
        <van-cell icon="location-o" title="比赛基地" :value="e.baseName" is-link :to="'/base/' + e.baseId" />
        <van-cell v-if="e.orgId" icon="cluster-o" title="主办组织" value="查看主页" is-link :to="'/org/' + e.orgId" />
        <van-cell icon="friends-o" title="报名人数" :value="e.signupCount + ' / ' + e.maxPlayers" />
        <van-cell icon="balance-o" title="报名服务费" :value="isPaid ? `¥${feeNum.toFixed(2)}（支持叠加券）` : '免费'" />
        <van-cell icon="label-o" title="赛制 / 规则" :value="`${FORMAT_MAP[e.format] || '积分编排赛'} · ${e.dealsPerRound || 9}副/${e.roundMinutes || 50}分`" />
        <van-cell v-if="e.contactName || e.contactPhone" icon="phone-o" title="赛事咨询" :value="[e.contactName, e.contactPhone].filter(Boolean).join(' · ')" :is-link="!!e.contactPhone" :url="e.contactPhone ? 'tel:' + e.contactPhone : undefined" />
        <van-cell icon="medal-o" title="冠军积分" :value="'+' + e.championPoints" />
      </van-cell-group>

      <template v-if="awards.length">
        <div class="section-title">荣誉榜单与电子证书 <span class="caption">点击生成海报</span></div>
        <div class="hscroll">
          <div v-for="a in awards" :key="a.id" class="award-card" @click="$router.push(`/event/${e.id}/cert/${a.id}`)">
            <div class="ac-top"><span>第 {{ a.ranking }} 名</span><b>+{{ a.pointsAwarded || 0 }}分</b></div>
            <div class="ac-title">{{ a.awardTitle }}</div>
            <div class="ac-name ellipsis">{{ a.memberName }}</div>
            <div class="ac-no">{{ a.certNo }} · 证书 ›</div>
          </div>
        </div>
      </template>

      <div class="section-title">赛事介绍</div>
      <div class="card card-pad text">{{ e.intro || '暂无介绍' }}</div>
      <div class="section-title">赛事规则</div>
      <div class="card card-pad text">{{ e.rules || '按照中国掼蛋竞赛规则执行。' }}</div>
      <template v-if="e.safetyNotice">
        <div class="section-title">安全告知书</div>
        <div class="card card-pad text" style="border-left:3px solid #c81e1e">{{ e.safetyNotice }}</div>
      </template>
      <template v-if="scores.length">
        <div class="section-title">成绩积分</div>
        <div class="card">
          <div v-for="s in scores" :key="s.id" class="srow">
            <span class="rk" :class="'r' + s.ranking">{{ s.ranking }}</span>
            <span class="ellipsis nm">{{ s.memberName }}</span>
            <span class="footnote ellipsis">{{ s.remark }}</span>
            <b class="pt">+{{ s.points }}</b>
          </div>
        </div>
      </template>
      <p class="footnote tip">本赛事为纯绿色智力竞技积分赛，报名服务费仅用于场地与赛事组织保障，成绩仅用于积分与段位评定。</p>
      <div class="bottom-bar">
        <template v-if="e.status === 0">
          <van-button v-if="mine?.role === 'partner'" round block disabled>{{ mine.partnerStatus === 1 ? '请在上方确认组队邀请' : '已作为搭档报名' }}</van-button>
          <template v-else-if="e.signed">
            <van-button v-if="isPaid" round block plain type="primary" @click="$router.push('/mine/merchant-orders?tab=p')">已报名 · 订单/退费</van-button>
            <van-button v-else round block plain @click="cancel">已报名 · 取消报名</van-button>
          </template>
          <van-button v-else round block type="primary" :disabled="e.signupCount >= e.maxPlayers" @click="openSignup">
            {{ e.signupCount >= e.maxPlayers ? '名额已满' : (isPaid ? `立即报名 · ¥${feeNum.toFixed(2)}` : '立即报名') }}
          </van-button>
        </template>
        <van-button v-else round block disabled>{{ EVENT_STATUS[e.status][0] }}</van-button>
      </div>
    </template>

    <van-action-sheet v-model:show="showSign" :title="isPaid ? '收费赛事报名（合规模拟支付）' : '赛事报名'">
      <van-form @submit="signup">
        <van-cell-group inset style="margin-top:8px">
          <van-field v-model="form.phone" label="联系电话" type="tel" maxlength="11" placeholder="默认使用注册手机号" />
          <van-field v-if="teamMode" v-model="form.teamName" label="队伍名称" maxlength="20" placeholder="双人/团体赛请填写" />
          <van-field v-if="teamMode" :model-value="form.partner?.nickname || ''" label="搭档" readonly is-link placeholder="从互关牌友中选择（选填）" @click="pick.mode = 'signup'; openPick()" />
        </van-cell-group>

        <template v-if="isPaid">
          <div class="cp-head">
            <span>选择优惠券（不同叠加组可叠加，同组互斥）</span>
            <span class="more" @click="showSign = false; $router.push('/activity/likes')">集赞领券 ›</span>
          </div>
          <div v-if="coupons.length" class="cp-list">
            <div v-for="cp in coupons" :key="cp.id" class="cp-item" :class="{ on: selectedCoupons.includes(cp.id) }" @click="toggleCoupon(cp)">
              <div class="cp-l">
                <div class="cp-nm">{{ cp.name }}</div>
                <div class="footnote">叠加组：{{ cp.stackGroup || 'DEFAULT' }} · 有效期至 {{ fmt(cp.expireTime, 'MM-DD') }}</div>
              </div>
              <b class="cp-v">-¥{{ Number(cp.discountAmount || 0).toFixed(0) }}</b>
              <van-icon :name="selectedCoupons.includes(cp.id) ? 'checked' : 'circle'" :color="selectedCoupons.includes(cp.id) ? 'var(--ios-red)' : 'var(--ios-text-3)'" size="20" />
            </div>
          </div>
          <div v-else class="footnote" style="margin:0 20px 8px">暂无可用立减券，可前往「集赞领券」解锁叠加券</div>
          <div class="fee-sum">
            <div><span>原价服务费</span><span>¥{{ feeNum.toFixed(2) }}</span></div>
            <div v-if="discountNum > 0" style="color:var(--ios-green)"><span>优惠券叠加抵扣（{{ selectedCoupons.length }}张）</span><span>-¥{{ discountNum.toFixed(2) }}</span></div>
            <div class="total"><span>实付金额</span><b>¥{{ payNum.toFixed(2) }}</b></div>
          </div>
        </template>

        <p v-if="teamMode" class="footnote" style="margin:8px 32px 0">选择搭档后，对方确认即组队成功；比赛积分两人各得一份。</p>
        <div style="padding:16px">
          <van-button round block type="primary" native-type="submit" :loading="submitting">
            {{ isPaid ? `提交订单并模拟支付 ¥${payNum.toFixed(2)}` : '确认报名' }}
          </van-button>
        </div>
      </van-form>
    </van-action-sheet>

    <van-dialog v-model:show="payDialog.show" title="合规模拟微信支付" show-cancel-button confirm-button-text="立即确认支付" cancel-button-text="稍后支付" :before-close="confirmMockPay">
      <div v-if="payDialog.order" class="pay-box">
        <div class="pb-amt">¥{{ Number(payDialog.order.payAmount || 0).toFixed(2) }}</div>
        <div class="caption">{{ payDialog.order.bizTitle }}</div>
        <div class="footnote" style="margin-top:8px">订单号：{{ payDialog.order.orderNo }}</div>
        <div v-if="Number(payDialog.order.discountAmount) > 0" class="footnote" style="color:var(--ios-green)">已使用优惠券抵扣 ¥{{ Number(payDialog.order.discountAmount).toFixed(2) }}</div>
        <div class="footnote" style="margin-top:6px;color:var(--ios-orange)">超时未支付将于 15 分钟后自动关单并释放名额（演示模拟支付，无真实扣款）</div>
      </div>
    </van-dialog>

    <van-action-sheet v-model:show="pick.show" title="选择搭档（互关牌友）">
      <div class="plist">
        <van-empty v-if="!pick.list.length" image-size="70" description="还没有互关牌友，先去关注常约的牌友吧" />
        <div v-for="f in pick.list" :key="f.id" class="prow" @click="choose(f)">
          <span class="ellipsis">{{ f.nickname }}</span><span class="caption">{{ RANKS[f.rankLevel] }}{{ f.games ? ' · 同局 ' + f.games + ' 次' : '' }}</span>
        </div>
      </div>
    </van-action-sheet>

    <van-popup v-model:show="evPoster.show" round style="width:86vw;max-width:360px;padding:14px;text-align:center">
      <div style="font-weight:700;margin-bottom:8px">赛事品牌邀请海报</div>
      <img v-if="evPoster.url" :src="evPoster.url" alt="赛事海报" style="width:100%;border-radius:10px;display:block" />
      <div class="footnote" style="margin:8px 0">长按保存或发送至微信群邀请牌友参赛</div>
      <div style="display:flex;gap:8px">
        <van-button block round size="small" plain @click="evPoster.show = false">关闭</van-button>
        <van-button block round size="small" type="primary" color="#c81e1e" @click="dlEventPoster">保存 PNG</van-button>
      </div>
    </van-popup>
  </div>
</template>
<script setup>
import { copyText } from '@/utils/clipboard'
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import QRCode from 'qrcode'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import { fmt, friendlyTime, EVENT_STATUS, RANKS, useDict, dictLabel } from '@/utils'
import NavBar from '@/components/NavBar.vue'

const FORMAT_MAP = { 1: '积分编排赛', 2: '随机团团转', 3: '单循环(贝格尔表)', 4: '双循环(贝格尔表)', 5: '单败淘汰赛' }
const route = useRoute(), router = useRouter()
const e = ref(null), scores = ref([]), awards = ref([]), showSign = ref(false), submitting = ref(false)
const form = reactive({ phone: '', teamName: '', partner: null })
const mine = ref(null), teamMode = ref(false)
const coupons = ref([]), selectedCoupons = ref([])
const payDialog = reactive({ show: false, order: null })
const PS = { 0: ['无搭档', 'gray'], 1: ['待确认', 'orange'], 2: ['已组队', 'green'], 3: ['搭档已婉拒', 'gray'] }
const pick = reactive({ show: false, list: [], mode: 'signup' })

const feeNum = computed(() => Number(e.value?.feeAmount || 0))
const isPaid = computed(() => feeNum.value > 0)
const discountNum = computed(() => {
  const sum = selectedCoupons.value.reduce((acc, id) => {
    const c = coupons.value.find(x => x.id === id)
    return acc + Number(c?.discountAmount || 0)
  }, 0)
  return Math.min(feeNum.value, sum)
})
const payNum = computed(() => Math.max(0, feeNum.value - discountNum.value))

function toggleCoupon(cp) {
  const idx = selectedCoupons.value.indexOf(cp.id)
  if (idx >= 0) { selectedCoupons.value.splice(idx, 1); return }
  const grp = cp.stackGroup || 'DEFAULT'
  const sameGrp = selectedCoupons.value.find(id => (coupons.value.find(x => x.id === id)?.stackGroup || 'DEFAULT') === grp)
  if (sameGrp) {
    selectedCoupons.value = selectedCoupons.value.filter(id => id !== sameGrp)
    showToast(`同叠加组（${grp}）互斥，已为您切换`)
  }
  selectedCoupons.value.push(cp.id)
}

async function openSignup() {
  if (needLogin()) return
  selectedCoupons.value = []
  if (isPaid.value) {
    coupons.value = (await get('/app/v25/my/discount-coupons', {}, { silent: true })).data || []
  }
  showSign.value = true
}

async function openPick() { if (needLogin()) return; pick.list = (await get('/app/social/friends', { type: 'friends' })).data; pick.show = true }
async function choose(f) {
  pick.show = false
  if (pick.mode === 'signup') { form.partner = f; return }
  const r = await post(`/app/events/${e.value.id}/partner/invite?partnerId=${f.id}`); showSuccessToast(r.msg); load()
}
async function respond(accept) { const r = await post(`/app/events/${e.value.id}/partner?accept=${accept}`); showSuccessToast(r.msg); load() }
async function quitTeam() { await showConfirmDialog({ title: '退出组队', message: '退出后队长将以个人名义参赛，确定退出吗？' }); const r = await post(`/app/events/${e.value.id}/partner/quit`); showSuccessToast(r.msg); load() }
const dict = useDict('gd_event_type')

async function load() {
  const r = await get('/app/events/' + route.params.id)
  e.value = r.data.event; scores.value = r.data.scores; mine.value = r.data.mine; teamMode.value = r.data.teamMode
  awards.value = (await get(`/app/v25/events/${route.params.id}/awards`, {}, { silent: true })).data || []
}
function needLogin() { if (!getToken()) { router.push({ path: '/login', query: { redirect: route.fullPath } }); return true } }

async function signup() {
  if (needLogin()) return
  submitting.value = true
  try {
    if (isPaid.value) {
      const r = await post(`/app/v25/events/${e.value.id}/order`, {
        phone: form.phone || null,
        teamName: form.teamName || null,
        partnerId: form.partner?.id || null,
        couponIds: selectedCoupons.value
      })
      showSign.value = false
      const ord = r.data
      if (ord.payStatus === 1) {
        showSuccessToast('优惠券全额抵扣，报名已生效')
        await load()
      } else {
        payDialog.order = ord
        payDialog.show = true
      }
    } else {
      const r = await post(`/app/events/${e.value.id}/signup`, { phone: form.phone || null, teamName: form.teamName || null, partnerId: form.partner?.id || null })
      showSign.value = false; showSuccessToast(r.msg); await load()
    }
  } finally { submitting.value = false }
}

async function confirmMockPay(action) {
  if (action !== 'confirm') {
    showToast('订单已保留，可在「我的订单」继续支付')
    load()
    return true
  }
  try {
    const r = await post(`/app/v25/pay/${payDialog.order.orderNo}/mock`)
    showSuccessToast(r.msg)
    await load()
    return true
  } catch { return false }
}

async function cancel() { try { await showConfirmDialog({ title: '取消报名', message: '确定取消该赛事报名吗？' }) } catch { return } await post(`/app/events/${e.value.id}/cancel`); showSuccessToast('已取消'); load() }
async function share() {
  const url = location.origin + location.pathname + '#/event/' + e.value.id
  if (navigator.share) { try { await navigator.share({ title: e.value.name, url }); return } catch { /* fallback */ } }
  await copyText(e.value.name + ' ' + url, '链接已复制')
}
const evPoster = reactive({ show: false, url: '' })
async function makeEventPoster() {
  if (!e.value) return
  try {
    const W = 720, H = 1020
    const cvs = document.createElement('canvas')
    cvs.width = W; cvs.height = H
    const ctx = cvs.getContext('2d')
    const g = ctx.createLinearGradient(0, 0, W, H)
    g.addColorStop(0, '#991b1b'); g.addColorStop(0.55, '#4c0f15'); g.addColorStop(1, '#151218')
    ctx.fillStyle = g; ctx.fillRect(0, 0, W, H)
    ctx.strokeStyle = 'rgba(253,230,138,.55)'; ctx.lineWidth = 3; ctx.strokeRect(26, 26, W - 52, H - 52)
    const logo = await new Promise(r => { const i = new Image(); i.crossOrigin = 'anonymous'; i.onload = () => r(i); i.onerror = () => r(null); i.src = import.meta.env.BASE_URL + 'logo.png' })
    if (logo) ctx.drawImage(logo, 54, 54, 72, 72)
    ctx.fillStyle = '#fef3c7'; ctx.font = 'bold 28px "PingFang SC",sans-serif'
    ctx.fillText('山城约掼 · 官方认证赛事', 142, 88)
    ctx.fillStyle = '#fde68a'; ctx.font = '18px "PingFang SC",sans-serif'
    ctx.fillText('重庆市沙坪坝区掼牌运动协会 · 文明竞技', 142, 118)
    ctx.fillStyle = 'rgba(255,255,255,.08)'; ctx.fillRect(48, 162, W - 96, 560)
    const tagTxt = ({ 1: '新手场', 2: '精英赛', 3: '主题赛', 4: '联谊赛', 5: '企业定制' })[e.value.eventTag] || '积分赛'
    ctx.fillStyle = '#fbbf24'; ctx.font = 'bold 22px "PingFang SC",sans-serif'
    ctx.fillText(`【${tagTxt} · ${FORMAT_MAP[e.value.format] || '积分编排赛'}】`, 80, 224)
    ctx.fillStyle = '#fff'; ctx.font = 'bold 38px "PingFang SC",sans-serif'
    const nm = String(e.value.name || '')
    ctx.fillText(nm.slice(0, 15), 80, 290)
    if (nm.length > 15) ctx.fillText(nm.slice(15, 30) + (nm.length > 30 ? '…' : ''), 80, 342)
    ctx.fillStyle = '#e5e7eb'; ctx.font = '24px "PingFang SC",sans-serif'
    const rows = [
      `🕒 比赛时间：${fmt(e.value.startTime, 'YYYY年M月D日 HH:mm')}`,
      `📍 举办基地：${e.value.baseName || '合作基地'}`,
      `🃏 赛制参数：${e.value.totalRounds || 3} 轮 · 每轮 ${e.value.dealsPerRound || 9} 副 / ${e.value.roundMinutes || 50} 分`,
      `🏆 冠军积分：+${e.value.championPoints || 100} 积分`,
      `🎫 报名费用：${isPaid.value ? '¥' + feeNum.value.toFixed(2) + '（支持叠加券）' : '免费积分赛'}`,
      `👥 报名进度：${e.value.signupCount || 0} / ${e.value.maxPlayers || 64} 人`
    ]
    rows.forEach((txt, i) => ctx.fillText(txt, 80, 424 + i * 48))
    const url = `${location.origin}${location.pathname}#/event/${e.value.id}`
    const qr = await QRCode.toDataURL(url, { width: 164, margin: 1 })
    const qImg = await new Promise(r => { const i = new Image(); i.onload = () => r(i); i.src = qr })
    ctx.fillStyle = '#fff'; ctx.fillRect(58, 768, 168, 168); ctx.drawImage(qImg, 62, 772, 160, 160)
    ctx.fillStyle = '#fef3c7'; ctx.font = 'bold 28px "PingFang SC",sans-serif'
    ctx.fillText('微信扫码 · 立即报名参赛', 252, 836)
    ctx.fillStyle = '#d1d5db'; ctx.font = '20px "PingFang SC",sans-serif'
    ctx.fillText('支持实时查桌 · 扫码录分 · 电子荣誉证书', 252, 878)
    ctx.fillStyle = '#fde68a'; ctx.font = '17px "PingFang SC",sans-serif'
    ctx.fillText('以牌会友 · 竞技修身 · 链接圈层 · 赋能社交', 252, 918)
    evPoster.url = cvs.toDataURL('image/png'); evPoster.show = true
  } catch { showToast('生成海报失败') }
}
function dlEventPoster() {
  const a = document.createElement('a'); a.href = evPoster.url; a.download = `${e.value?.name || '赛事邀请海报'}.png`; a.click()
}
onMounted(load)
</script>
<style scoped>
.team { border: 1.5px solid var(--ios-green); } .team.pend { border-color: #ff9500; }
.team .tt { display: flex; align-items: center; gap: 6px; margin-bottom: 4px; } .team .tt .chip { margin-left: auto; }
.tops { display: flex; align-items: center; justify-content: flex-end; gap: 8px; margin-top: 10px; flex-wrap: wrap; } .tops .caption { margin-right: auto; }
.plist { padding: 0 16px 20px; max-height: 50vh; overflow-y: auto; }
.prow { display: flex; justify-content: space-between; align-items: center; gap: 10px; padding: 14px 4px; border-bottom: .5px solid var(--ios-sep); }
.live { display: flex; align-items: center; justify-content: space-between; gap: 10px; border: 1.5px solid var(--ios-red); }
.live-btns { display: flex; gap: 6px; flex-shrink: 0; }
.hero { width: 100%; aspect-ratio: 16 / 8; object-fit: cover; display: block; }
.head { padding: 14px 20px 12px; } .head h2 { margin: 8px 0 0; font-size: 24px; }
.chips { display: flex; gap: 6px; flex-wrap: wrap; }
.text { line-height: 1.65; white-space: pre-wrap; font-size: 15px; }
.hscroll { display: flex; gap: 10px; overflow-x: auto; padding: 0 16px 4px; scrollbar-width: none; }
.hscroll::-webkit-scrollbar { display: none; }
.award-card {
  flex: 0 0 60%; border-radius: 14px; padding: 12px 14px; color: #f5f5f7;
  background: linear-gradient(135deg, #24212a, #131317); border: 1px solid rgba(212,163,90,.45);
}
.ac-top { display: flex; justify-content: space-between; font-size: 11px; color: #d4a35a; }
.ac-title { font-size: 17px; font-weight: 700; color: #fae8c2; margin: 4px 0 2px; }
.ac-name { font-size: 14px; font-weight: 600; color: #fff; }
.ac-no { font-size: 11px; color: #98989f; margin-top: 6px; }
.srow { display: flex; align-items: center; gap: 10px; padding: 11px 16px; position: relative; }
.srow + .srow::before { content: ''; position: absolute; top: 0; left: 50px; right: 0; border-top: .5px solid var(--ios-sep); }
.rk { width: 24px; height: 24px; border-radius: 50%; font-size: 13px; font-weight: 600; display: flex; align-items: center; justify-content: center; background: var(--ios-fill); flex-shrink: 0; }
.rk.r1 { background: #ffd60a; color: #6b4e00; } .rk.r2 { background: #d1d1d6; color: #3a3a3c; } .rk.r3 { background: #d0a067; color: #fff; }
.nm { font-weight: 500; flex-shrink: 0; max-width: 40%; } .pt { margin-left: auto; color: var(--ios-red); flex-shrink: 0; }
.tip { margin: 4px 32px 80px; }
.cp-head { display: flex; justify-content: space-between; align-items: center; padding: 12px 20px 6px; font-size: 12px; color: var(--ios-text-2); }
.cp-head .more { color: var(--ios-red); font-weight: 600; }
.cp-list { max-height: 170px; overflow-y: auto; padding: 0 16px; display: flex; flex-direction: column; gap: 8px; }
.cp-item {
  display: flex; align-items: center; gap: 10px; padding: 10px 12px; border-radius: 12px;
  background: var(--ios-fill); border: 1.2px solid transparent;
}
.cp-item.on { border-color: var(--ios-red); background: rgba(255,59,48,.08); }
.cp-l { flex: 1; min-width: 0; }
.cp-nm { font-size: 14px; font-weight: 600; }
.cp-v { color: var(--ios-red); font-size: 16px; font-variant-numeric: tabular-nums; }
.fee-sum { margin: 12px 16px 0; padding: 10px 14px; border-radius: 12px; background: var(--ios-fill); display: flex; flex-direction: column; gap: 4px; font-size: 13px; }
.fee-sum > div { display: flex; justify-content: space-between; }
.fee-sum .total { border-top: .5px solid var(--ios-sep); padding-top: 6px; margin-top: 2px; font-weight: 700; font-size: 15px; }
.fee-sum .total b { color: var(--ios-red); font-size: 18px; }
.pay-box { padding: 18px 20px 22px; text-align: center; }
.pb-amt { font-size: 34px; font-weight: 800; color: var(--ios-red); font-variant-numeric: tabular-nums; margin-bottom: 4px; }
</style>
