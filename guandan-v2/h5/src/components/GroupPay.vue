<template>
  <van-popup v-model:show="showBase" round position="bottom">
    <van-picker title="选择会员卡适用基地" :columns="baseCols" @confirm="onBase" @cancel="showBase = false" />
  </van-popup>
  <van-popup v-model:show="showPay" round position="bottom" :close-on-click-overlay="false" closeable>
    <div v-if="order" class="pay">
      <div class="caption">微信支付（模拟）</div>
      <div class="pp">¥{{ Number(order.amount) }}</div>
      <div class="footnote">{{ order.cardName }} · {{ baseName }}</div>
      <div class="footnote">拼团价，未成团自动全额退款</div>
      <van-button round block type="success" :loading="paying" style="margin-top:20px" @click="pay">确认支付</van-button>
    </div>
  </van-popup>
</template>
<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showDialog, showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import { fmt } from '@/utils'
/** 拼团下单：选基地 → 创建订单 → 模拟支付。mode: start（发起，id=活动ID）/ join（参团，id=团ID） */
const emit = defineEmits(['paid'])
const route = useRoute(), router = useRouter()
const bases = ref([]), showBase = ref(false), showPay = ref(false), paying = ref(false), order = ref(null), baseId = ref(null)
let mode = 'start', target = null, teamId = null
const baseCols = computed(() => bases.value.map(b => ({ text: b.name, value: b.id })))
const baseName = computed(() => bases.value.find(b => b.id === baseId.value)?.name || '')
async function open(m, id) {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  mode = m; target = id
  if (!bases.value.length) bases.value = (await get('/app/bases', { pageSize: 50 })).data.records
  showBase.value = true
}
async function onBase({ selectedValues }) {
  baseId.value = selectedValues[0]; showBase.value = false
  const url = mode === 'start' ? `/app/activity/${target}/group` : `/app/activity/team/${target}/join`
  const r = (await post(url, { baseId: baseId.value })).data
  order.value = r.order; teamId = r.teamId; showPay.value = true
}
async function pay() {
  paying.value = true
  try {
    const r = await post(`/app/mine/orders/${order.value.orderNo}/pay`)
    showPay.value = false
    if (r.data) await showDialog({ title: '拼团成功', message: `${r.data.cardName} 已发放\n${r.data.totalTimes} 次 · ${fmt(r.data.expireTime, 'YYYY-MM-DD')} 到期` })
    else showSuccessToast('支付成功，邀请牌友参团吧')
    emit('paid', teamId)
  } finally { paying.value = false }
}
defineExpose({ open })
</script>
<style scoped>
.pay { padding: 30px 24px calc(24px + env(safe-area-inset-bottom)); text-align: center; }
.pp { font-size: 40px; font-weight: 700; margin: 8px 0; }
</style>
