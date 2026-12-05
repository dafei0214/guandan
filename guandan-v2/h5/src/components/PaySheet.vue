<template>
  <van-popup :show="show" round position="bottom" :close-on-click-overlay="false" closeable @update:show="v => emit('update:show', v)">
    <div class="pay">
      <div class="caption">{{ title || '确认支付' }}</div>
      <div class="pp">¥{{ Number(amount || 0).toFixed(2) }}</div>
      <div v-if="desc" class="footnote">{{ desc }}</div>
      <div class="opts">
        <div v-if="wallet.enabled" class="opt" :class="{ on: ch === 4, dis: !enough }" @click="enough && (ch = 4)">
          <van-icon name="balance-pay" color="#ff9500" size="24" />
          <div class="ot"><b>余额支付</b><div class="footnote">可用余额 ¥{{ Number(wallet.balance || 0).toFixed(2) }}<template v-if="!enough"> · 余额不足</template></div></div>
          <span v-if="!enough" class="topup" @click.stop="goTopup">去充值</span>
          <van-icon v-else :name="ch === 4 ? 'checked' : 'circle'" :color="ch === 4 ? 'var(--ios-red)' : 'var(--ios-text-3)'" size="20" />
        </div>
        <div class="opt" :class="{ on: ch === 1 }" @click="ch = 1">
          <van-icon name="wechat-pay" color="#07c160" size="24" />
          <div class="ot"><b>微信支付</b><div class="footnote">演示环境为模拟支付</div></div>
          <van-icon :name="ch === 1 ? 'checked' : 'circle'" :color="ch === 1 ? 'var(--ios-red)' : 'var(--ios-text-3)'" size="20" />
        </div>
      </div>
      <div v-if="rule" class="rule-bar" @click="showRule = true">
        <van-icon name="info-o" color="#b45309" />
        <span class="ellipsis">{{ rule.summaryLine }}</span>
        <em>详情 ›</em>
      </div>
      <div class="minor-tip">未满 {{ comp.blockUnderAge || 16 }} 周岁限制消费 · 掼豆不可提现</div>
      <van-button round block type="primary" :loading="loading" @click="emit('pay', ch)">确认支付</van-button>
    </div>
  </van-popup>
  <van-popup v-model:show="showRule" round position="bottom" closeable :style="{ padding: '18px 18px 26px', maxHeight: '70vh' }">
    <div style="font-size:16px;font-weight:800;margin-bottom:10px">{{ rule?.bizName }} · 退款规则</div>
    <div style="font-size:12px;color:#991b1b;background:#fef2f2;padding:6px 10px;border-radius:8px;margin-bottom:10px">
      到账时效：{{ rule?.arrivalDesc }}
    </div>
    <pre style="white-space:pre-wrap;font-family:inherit;font-size:13px;line-height:1.65;color:var(--ios-text-2);margin:0 0 10px">{{ rule?.ruleText }}</pre>
    <div style="font-size:12px;color:#b45309;background:#fffbeb;padding:6px 10px;border-radius:8px">{{ rule?.beanRevertTip }}</div>
  </van-popup>
</template>
<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { get } from '@/api/request'
import { useComplianceStore } from '@/store/compliance'
/** 统一收银台：余额支付（渠道 4）/ 模拟微信支付（渠道 1） + 实时退款规则展示 */
const props = defineProps({ show: Boolean, amount: [Number, String], title: String, desc: String, bizType: String, loading: Boolean })
const emit = defineEmits(['update:show', 'pay'])
const router = useRouter()
const comp = useComplianceStore()
const wallet = ref({ enabled: false, balance: 0 }), ch = ref(1), showRule = ref(false)
const enough = computed(() => Number(wallet.value.balance || 0) >= Number(props.amount || 0))
const rule = computed(() => comp.ruleFor(props.bizType, props.title))
watch(() => props.show, async v => {
  if (!v) return
  comp.load()
  try { wallet.value = (await get('/app/wallet', null, { silent: true })).data } catch { wallet.value = { enabled: false, balance: 0 } }
  ch.value = wallet.value.enabled && enough.value ? 4 : 1
})
function goTopup() { emit('update:show', false); router.push('/mine/wallet') }
</script>
<style scoped>
.pay { padding: 30px 20px calc(20px + env(safe-area-inset-bottom)); text-align: center; }
.pp { font-size: 40px; font-weight: 700; margin: 6px 0; }
.opts { margin: 18px 0 10px; border-radius: 14px; background: var(--ios-bg); text-align: left; }
.opt { display: flex; align-items: center; gap: 12px; padding: 14px; position: relative; }
.opt + .opt::before { content: ''; position: absolute; top: 0; left: 50px; right: 0; border-top: .5px solid var(--ios-sep); }
.opt.dis { opacity: .6; }
.ot { flex: 1; min-width: 0; }
.topup { color: var(--ios-red); font-size: 13px; font-weight: 600; flex-shrink: 0; }
.rule-bar { display: flex; align-items: center; gap: 6px; padding: 7px 10px; border-radius: 10px; background: #fffbeb; color: #92400e; font-size: 11.5px; text-align: left; cursor: pointer; margin-bottom: 6px; }
.rule-bar em { font-style: normal; color: #c81e1e; font-weight: 600; margin-left: auto; flex-shrink: 0; }
.minor-tip { font-size: 11px; color: var(--ios-text-3); margin-bottom: 12px; }
</style>
