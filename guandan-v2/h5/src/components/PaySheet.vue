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
      <van-button round block type="primary" :loading="loading" @click="emit('pay', ch)">确认支付</van-button>
    </div>
  </van-popup>
</template>
<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { get } from '@/api/request'
/** 统一收银台：余额支付（渠道 4）/ 模拟微信支付（渠道 1） */
const props = defineProps({ show: Boolean, amount: [Number, String], title: String, desc: String, loading: Boolean })
const emit = defineEmits(['update:show', 'pay'])
const router = useRouter()
const wallet = ref({ enabled: false, balance: 0 }), ch = ref(1)
const enough = computed(() => Number(wallet.value.balance || 0) >= Number(props.amount || 0))
watch(() => props.show, async v => {
  if (!v) return
  try { wallet.value = (await get('/app/wallet', null, { silent: true })).data } catch { wallet.value = { enabled: false, balance: 0 } }
  ch.value = wallet.value.enabled && enough.value ? 4 : 1
})
function goTopup() { emit('update:show', false); router.push('/mine/wallet') }
</script>
<style scoped>
.pay { padding: 30px 20px calc(20px + env(safe-area-inset-bottom)); text-align: center; }
.pp { font-size: 40px; font-weight: 700; margin: 6px 0; }
.opts { margin: 18px 0; border-radius: 14px; background: var(--ios-bg); text-align: left; }
.opt { display: flex; align-items: center; gap: 12px; padding: 14px; position: relative; }
.opt + .opt::before { content: ''; position: absolute; top: 0; left: 50px; right: 0; border-top: .5px solid var(--ios-sep); }
.opt.dis { opacity: .6; }
.ot { flex: 1; min-width: 0; }
.topup { color: var(--ios-red); font-size: 13px; font-weight: 600; flex-shrink: 0; }
</style>
