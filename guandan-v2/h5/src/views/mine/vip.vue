<template>
  <div class="page no-tab">
    <NavBar title="五档平台会员与银票" />
    <div class="vip-hero" :style="{ background: `linear-gradient(135deg, ${curPlan.badgeColor || '#1f2937'}, #0f172a)` }">
      <div class="vh-top">
        <span class="vh-tag">平台年费会员 · 最优折不叠加</span>
        <span class="vh-link" @click="$router.push('/mine/member')">211/985 场馆卡 ›</span>
      </div>
      <h2>{{ st.planName || '体验卡' }}</h2>
      <div class="vh-sub">
        {{ st.active ? `有效期至 ${String(st.expireTime || '').slice(0, 10)}` : '开通后享赛事/包间/商城专属折扣，与场馆卡并存按最优折执行' }}
      </div>
      <div class="vh-bal">
        <div><b>¥{{ fmt(st.silverBalance) }}</b><span>银票预付</span></div>
        <div><b>{{ st.beans || 0 }}</b><span>可用掼豆</span></div>
        <div><b>{{ st.unlimitedCardCount || 0 }}</b><span>不限次场馆卡</span></div>
        <van-button size="mini" round color="#fde68a" style="color:#78350f;font-weight:700" @click="showSilver = true">充银票</van-button>
      </div>
    </div>

    <div class="section-title">选择平台会员档位（BP 表 5）</div>
    <div class="plan-list">
      <div v-for="p in st.plans" :key="p.planCode" class="p-card" :class="{ on: picked === p.planCode }" @click="picked = p.planCode">
        <div class="p-hd">
          <span class="p-dot" :style="{ background: p.badgeColor }" />
          <b>{{ p.planName }}</b>
          <span class="p-crowd">{{ p.fitCrowd }}</span>
          <span class="p-price">¥{{ Number(p.annualPrice) }}<small v-if="p.annualPrice > 0">/年</small></span>
        </div>
        <div class="p-tags">
          <span>赛事 {{ p.freeEventFlag === 1 || p.eventDiscount === 0 ? '免报名' : (p.eventDiscount === 100 ? '原价' : p.eventDiscount / 10 + '折') }}</span>
          <span>包间 {{ p.roomDiscount === 100 ? '原价' : p.roomDiscount / 10 + '折' }}</span>
          <span>商城 {{ p.shopDiscount === 100 ? '原价' : p.shopDiscount / 10 + '折' }}</span>
          <span v-if="p.monthlyVouchers > 0">月券×{{ p.monthlyVouchers }}</span>
          <span v-if="p.coachLessons > 0">教练课×{{ p.coachLessons }}</span>
          <span v-if="p.crossCityFlag === 1">跨城约局</span>
        </div>
        <div class="footnote">{{ p.benefitsText }}</div>
        <div v-if="p.beanRenewMonthly > 0" class="bean-bar">
          <span>支持 <b>{{ p.beanRenewMonthly }}</b> 不可提现掼豆抵 1 个月</span>
          <van-button size="mini" round plain type="danger" :disabled="isDowngrade(p)" :loading="busy" @click.stop="renewBeans(p)">{{ isDowngrade(p) ? '已享更高档' : '2000豆兑1月' }}</van-button>
        </div>
      </div>
    </div>

    <div style="padding:10px 16px">
      <van-button round block type="primary" color="linear-gradient(135deg,#c81e1e,#991b1b)" :disabled="!selPlan || selPlan.annualPrice <= 0 || isDowngrade(selPlan)" :loading="busy" @click="showPay = true">
        {{ payBtnText }}
      </van-button>
    </div>

    <!-- 最优折不叠加试算器 -->
    <div class="section-title">最优折不叠加 & 掼豆补差试算</div>
    <div class="card card-pad calc">
      <div class="c-row">
        <select v-model="calc.scene" class="c-sel">
          <option value="EVENT">赛事报名</option>
          <option value="ROOM">商务包间</option>
          <option value="HALL">开放赛台</option>
          <option value="SHOP">自营商城</option>
        </select>
        <input v-model.number="calc.amount" type="number" class="c-in" placeholder="原价(元)" />
        <input v-model.number="calc.promoPct" type="number" class="c-in" placeholder="活动折如85" />
        <van-button size="small" type="primary" @click="runCalc">试算</van-button>
      </div>
      <div v-if="calcRes" class="c-res">
        <div>实付 <b>¥{{ fmt(calcRes.finalAmount) }}</b>（省 ¥{{ fmt(calcRes.savedAmount) }}）</div>
        <div class="footnote">命中：{{ calcRes.appliedSource }}</div>
        <div v-if="mixRes && calc.scene === 'EVENT'" class="footnote" style="color:#92400e;margin-top:3px">
          10:1 掼豆抵扣参考：可用 {{ mixRes.useBeans }} 豆抵 ¥{{ fmt(mixRes.beanDeduction) }}，现金补差 ¥{{ fmt(mixRes.cashTopUp) }}
        </div>
        <div class="footnote">{{ calcRes.ruleNote }}</div>
      </div>
    </div>

    <!-- 银票近期流水 -->
    <div class="section-title">银票预付流水（近 30 笔）</div>
    <div v-if="silverLogs.length" class="card">
      <div v-for="l in silverLogs" :key="l.id" class="log-row">
        <div>
          <b style="font-size:13px">{{ l.remark || l.bizType }}</b>
          <div class="footnote">{{ l.bizNo }} · {{ String(l.createTime || '').replace('T',' ').slice(0,16) }}</div>
        </div>
        <div style="text-align:right">
          <b :style="{ color: Number(l.changeAmount) >= 0 ? '#16a34a' : '#c81e1e', fontSize: '14px' }">
            {{ Number(l.changeAmount) >= 0 ? '+' : '' }}{{ fmt(l.changeAmount) }}
          </b>
          <div class="footnote">余 ¥{{ fmt(l.afterAmount) }}</div>
        </div>
      </div>
    </div>
    <div v-else class="card card-pad footnote" style="text-align:center">暂无银票收支流水，点击上方「充银票」即可体验门店快捷结账</div>

    <!-- 开通/续费记录 -->
    <template v-if="st.records?.length">
      <div class="section-title">平台会员开通记录</div>
      <div class="card">
        <div v-for="r in st.records" :key="r.id" class="log-row">
          <div>
            <b style="font-size:13px">{{ r.planName }}</b>
            <div class="footnote">{{ r.remark || r.payMode }} · 至 {{ String(r.expireTime || '').slice(0,10) }}</div>
          </div>
          <b style="font-size:13px;color:#334155">{{ r.beansUsed > 0 ? `${r.beansUsed} 豆` : `¥${fmt(r.payAmount)}` }}</b>
        </div>
      </div>
    </template>
    <div style="height:28px" />

    <PaySheet v-model:show="showPay" :amount="selPlan?.annualPrice" :title="selPlan ? `开通平台${selPlan.planName}` : '开通会员'" biz-type="CARD" :loading="busy" @pay="payVip" />
    <van-popup v-model:show="showSilver" round position="bottom" closeable :style="{ padding: '18px 16px 26px' }">
      <div style="font-size:16px;font-weight:800;text-align:center;margin-bottom:12px">门店银票预付充值</div>
      <div class="slv-grid">
        <div v-for="a in [100, 200, 500, 1000]" :key="a" class="sg" :class="{ on: slvAmt === a }" @click="slvAmt = a">¥{{ a }}</div>
      </div>
      <div class="slv-ch">
        <span :class="{ on: slvCh === 1 }" @click="slvCh = 1">模拟微信直充</span>
        <span :class="{ on: slvCh === 4 }" @click="slvCh = 4">储值余额转入（余 ¥{{ fmt(st.balance) }}）</span>
      </div>
      <p class="footnote" style="margin:8px 0 12px">银票专用于门店开台、续时与茶水消费，属预收款专户留痕管理。</p>
      <van-button round block type="primary" :loading="busy" @click="doRechargeSilver">
        {{ slvCh === 4 ? `储值转入 ¥${slvAmt} 银票` : `模拟微信充入 ¥${slvAmt} 银票` }}
      </van-button>
    </van-popup>
  </div>
</template>
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { showConfirmDialog, showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import { useUserStore } from '@/store/user'
import NavBar from '@/components/NavBar.vue'
import PaySheet from '@/components/PaySheet.vue'

const user = useUserStore()
const st = ref({ plans: [], records: [], planName: '体验卡', silverBalance: 0, balance: 0, beans: 0 })
const silverLogs = ref([])
const picked = ref('FRIEND'), busy = ref(false), showPay = ref(false), showSilver = ref(false), slvAmt = ref(200), slvCh = ref(1)
const calc = reactive({ scene: 'EVENT', amount: 100, promoPct: 85 }), calcRes = ref(null), mixRes = ref(null)
const fmt = v => Number(v || 0).toFixed(2)
const curPlan = computed(() => st.value.plan || {})
const selPlan = computed(() => (st.value.plans || []).find(p => p.planCode === picked.value))
const isDowngrade = p => Boolean(st.value.active && p && (curPlan.value.tierLevel || 0) > (p.tierLevel || 0))
const payBtnText = computed(() => {
  const p = selPlan.value
  if (!p || p.annualPrice <= 0) return '当前所选为免费体验卡'
  if (isDowngrade(p)) return `当前【${st.value.planName}】有效，不支持降级`
  return (st.value.active && st.value.planCode === p.planCode ? '续费 ' : '立即开通 ') + `${p.planName} · ¥${Number(p.annualPrice)}`
})

async function load() {
  const [v, sl] = await Promise.all([get('/app/ops/vip/my'), get('/app/ops/silver/logs')])
  st.value = v.data || st.value
  silverLogs.value = sl.data || []
  runCalc()
}
async function payVip(ch) {
  busy.value = true
  try {
    await post('/app/ops/vip/buy', { planCode: picked.value, payChannel: ch })
    showPay.value = false; showSuccessToast('会员开通成功')
    await Promise.all([load(), user.load()])
  } finally { busy.value = false }
}
async function renewBeans(p) {
  try {
    await showConfirmDialog({ title: '掼豆兑换会员', message: `确定消耗 ${p.beanRenewMonthly} 不可提现掼豆兑换 1 个月【${p.planName}】吗？` })
  } catch { return }
  busy.value = true
  try {
    await post('/app/ops/vip/renew-beans', { planCode: p.planCode, months: 1 })
    showSuccessToast('兑换成功')
    await Promise.all([load(), user.load()])
  } finally { busy.value = false }
}
async function doRechargeSilver() {
  busy.value = true
  try {
    await post('/app/ops/silver/recharge', { amount: slvAmt.value, payChannel: slvCh.value })
    showSilver.value = false; showSuccessToast('银票充值成功')
    await Promise.all([load(), user.load()])
  } finally { busy.value = false }
}
async function runCalc() {
  const r = (await get('/app/ops/pricing/best', { scene: calc.scene, baseId: 7, amount: calc.amount || 100, promoPct: calc.promoPct === '' || calc.promoPct === null ? undefined : calc.promoPct })).data
  calcRes.value = r
  if (calc.scene === 'EVENT' && r) {
    mixRes.value = (await get('/app/ops/pricing/bean-mix', { feeAmount: r.finalAmount, beans: st.value.beans || 0 })).data
  } else {
    mixRes.value = null
  }
}
onMounted(load)
</script>
<style scoped>
.vip-hero { margin: 12px 16px 0; border-radius: 18px; padding: 16px; color: #fef3c7; }
.vh-top { display: flex; justify-content: space-between; font-size: 11.5px; opacity: .9; }
.vh-link { text-decoration: underline; cursor: pointer; }
.vip-hero h2 { margin: 8px 0 4px; font-size: 24px; color: #fff; }
.vh-sub { font-size: 12px; opacity: .88; line-height: 1.45; }
.vh-bal { display: flex; align-items: center; gap: 14px; margin-top: 12px; padding-top: 10px; border-top: 1px solid rgba(255,255,255,.15); }
.vh-bal > div { flex: 1; } .vh-bal b { display: block; font-size: 15px; color: #fff; } .vh-bal span { font-size: 10.5px; opacity: .82; }
.plan-list { display: flex; flex-direction: column; gap: 10px; padding: 0 16px; }
.p-card { background: var(--ios-card); border-radius: 14px; padding: 12px 14px; border: 1.5px solid transparent; cursor: pointer; }
.p-card.on { border-color: #c81e1e; background: #fffbfb; }
.p-hd { display: flex; align-items: center; gap: 6px; }
.p-dot { width: 10px; height: 10px; border-radius: 50%; }
.p-crowd { font-size: 11px; color: var(--ios-text-3); }
.p-price { margin-left: auto; font-size: 18px; font-weight: 800; color: #c81e1e; } .p-price small { font-size: 11px; font-weight: 400; }
.p-tags { display: flex; flex-wrap: wrap; gap: 5px; margin: 7px 0 5px; }
.p-tags span { font-size: 10.5px; background: var(--ios-bg); color: var(--ios-text-2); padding: 2px 7px; border-radius: 6px; }
.bean-bar { margin-top: 8px; padding-top: 7px; border-top: .5px dashed var(--ios-sep); display: flex; align-items: center; justify-content: space-between; font-size: 12px; color: #991b1b; }
.c-row { display: flex; gap: 6px; align-items: center; }
.c-sel, .c-in { height: 32px; border: 1px solid var(--ios-sep); border-radius: 8px; padding: 0 6px; font-size: 12.5px; background: var(--ios-bg); min-width: 0; }
.c-in { width: 78px; flex: 1; }
.c-res { margin-top: 10px; padding: 8px 10px; border-radius: 10px; background: #fef2f2; font-size: 13px; color: #7f1d1d; }
.slv-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; }
.sg { text-align: center; padding: 12px 0; border-radius: 10px; background: var(--ios-bg); font-weight: 700; cursor: pointer; }
.sg.on { background: #fef2f2; color: #c81e1e; border: 1px solid #dc2626; }
.slv-ch { display: flex; gap: 8px; margin-top: 10px; }
.slv-ch span { flex: 1; text-align: center; font-size: 12px; padding: 8px 6px; border-radius: 8px; background: var(--ios-bg); color: var(--ios-text-2); cursor: pointer; border: 1px solid transparent; }
.slv-ch span.on { background: #eff6ff; color: #1d4ed8; border-color: #3b82f6; font-weight: 700; }
.log-row { display: flex; justify-content: space-between; align-items: center; gap: 10px; padding: 10px 14px; position: relative; }
.log-row + .log-row::before { content: ''; position: absolute; top: 0; left: 14px; right: 14px; border-top: .5px solid var(--ios-sep); }
</style>
