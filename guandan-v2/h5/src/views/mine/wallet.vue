<template>
  <div class="page no-tab">
    <NavBar />
    <van-pull-refresh v-model="refreshing" @refresh="load">
      <template v-if="w">
        <div class="hero">
          <div class="cap">账户余额（元）</div>
          <div class="bn">{{ money(w.balance) }}</div>
          <div class="cap">可用于开通会员卡、购买周边商家商品、支付牌桌台费</div>
        </div>
        <template v-if="w.enabled">
          <div class="section-title">充值</div>
          <div class="plans">
            <div v-for="p in w.plans" :key="p.id" class="plan" :class="{ on: sel === p.id }" @click="sel = p.id; custom = ''">
              <b>¥{{ Number(p.payAmount) }}</b>
              <span v-if="Number(p.giftAmount) > 0" class="gift">送 ¥{{ Number(p.giftAmount) }}</span>
              <span v-else class="footnote">{{ p.name }}</span>
            </div>
          </div>
          <div class="card cus">
            <van-field v-model="custom" type="digit" label="自定义金额" :placeholder="`最低 ${w.minRecharge} 元，不享赠送`" @focus="sel = null" />
          </div>
          <div class="bar">
            <van-button round block type="primary" :loading="paying" :disabled="!amount" @click="recharge">{{ amount ? `充值 ¥${amount}` : '请选择充值金额' }}</van-button>
            <p class="footnote">演示环境为模拟支付。赠送金额不可单独退款，充值本金可联系客服原路退回。</p>
          </div>
        </template>
        <p v-else class="footnote off">储值功能暂未开放</p>
        <div class="section-title">余额明细</div>
        <div class="card">
          <div v-for="l in logs" :key="l.id" class="log">
            <div class="main"><div class="ellipsis">{{ l.remark || dictLabel(dict, 'gd_balance_type', l.bizType) }}</div><div class="footnote">{{ fmt(l.createTime) }} · 余额 {{ money(l.afterAmount) }}</div></div>
            <b :class="l.changeAmount > 0 ? 'g' : 'r'">{{ l.changeAmount > 0 ? '+' : '' }}{{ money(l.changeAmount) }}</b>
          </div>
          <div v-if="more" class="more" @click="loadLogs()">查看更多</div>
          <van-empty v-if="!logs.length" description="还没有余额变动" />
        </div>
      </template>
    </van-pull-refresh>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import { fmt, useDict, dictLabel } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const dict = useDict('gd_balance_type')
const w = ref(null), logs = ref([]), more = ref(false), refreshing = ref(false), paying = ref(false), sel = ref(null), custom = ref('')
let page = 1
const money = v => Number(v || 0).toFixed(2)
const amount = computed(() => custom.value ? Number(custom.value) : Number(w.value?.plans.find(p => p.id === sel.value)?.payAmount || 0))
async function loadLogs(reset) {
  if (reset) { page = 1; logs.value = [] }
  const r = (await get('/app/wallet/logs', { pageNum: page, pageSize: 15 })).data
  logs.value.push(...r.records); more.value = r.hasMore; page++
}
async function load() {
  try {
    w.value = (await get('/app/wallet')).data
    if (sel.value == null && !custom.value && w.value.plans.length) sel.value = w.value.plans[Math.min(1, w.value.plans.length - 1)].id
    await loadLogs(true)
  } finally { refreshing.value = false }
}
async function recharge() {
  paying.value = true
  try {
    const o = (await post('/app/wallet/recharge', custom.value ? { amount: Number(custom.value) } : { planId: sel.value })).data
    const r = await post(`/app/wallet/recharge/${o.orderNo}/pay`)
    showSuccessToast(r.msg); custom.value = ''; load()
  } finally { paying.value = false }
}
onMounted(load)
</script>
<style scoped>
.hero { margin: 12px 16px 0; border-radius: 18px; padding: 20px 16px; color: #fff; background: linear-gradient(135deg, #ff9f0a, #ff3b30); }
.cap { font-size: 13px; opacity: .9; } .bn { font-size: 40px; font-weight: 700; font-variant-numeric: tabular-nums; margin: 4px 0 8px; }
.plans { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; margin: 0 16px; }
.plan { background: var(--ios-card); border-radius: 14px; padding: 14px; display: flex; flex-direction: column; gap: 4px; border: 2px solid transparent; }
.plan b { font-size: 22px; } .plan.on { border-color: var(--ios-red); }
.gift { color: var(--ios-red); font-size: 13px; font-weight: 600; }
.cus { margin-top: 10px; }
.bar { padding: 14px 16px 0; } .bar .footnote { margin-top: 8px; text-align: center; }
.off { margin: 14px 20px; }
.log { display: flex; align-items: center; gap: 10px; padding: 12px 16px; position: relative; }
.log + .log::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.log b { font-size: 17px; font-variant-numeric: tabular-nums; } .main { flex: 1; min-width: 0; }
.r { color: var(--ios-red); } .g { color: var(--ios-green); }
.more { text-align: center; padding: 12px; color: var(--ios-red); font-size: 14px; border-top: .5px solid var(--ios-sep); }
</style>
