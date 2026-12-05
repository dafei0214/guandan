<template>
  <div class="page no-tab">
    <NavBar />
    <div style="height:10px" />
    <van-pull-refresh v-model="state.refreshing" @refresh="onRefresh">
      <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="没有更多了" @load="onLoad">
        <div v-for="o in list" :key="o.id" class="card card-pad">
          <div class="r1"><b>{{ o.cardName }}</b><span class="chip" :class="PAY[o.payStatus]">{{ dictLabel(dict, 'gd_pay_status', o.payStatus) }}</span></div>
          <div class="caption">{{ o.baseName }}</div>
          <div class="r2"><span class="footnote">{{ o.orderNo }} · {{ fmt(o.createTime) }}</span><b>¥{{ Number(o.amount) }}</b></div>
          <div v-if="o.payStatus === 0" class="r3"><van-button size="small" round type="primary" @click="pay(o)">继续支付</van-button></div>
        </div>
        <van-empty v-if="state.finished && !list.length" description="暂无开卡记录" />
      </van-list>
    </van-pull-refresh>
    <PaySheet v-model:show="showPay" :amount="cur?.amount" title="开通会员卡" :desc="cur?.cardName" :loading="paying" @pay="doPay" />
  </div>
</template>
<script setup>
import { ref } from 'vue'
import { showSuccessToast } from 'vant'
import { post } from '@/api/request'
import { useList } from '@/utils/useList'
import { fmt, useDict, dictLabel } from '@/utils'
import NavBar from '@/components/NavBar.vue'
import PaySheet from '@/components/PaySheet.vue'
const PAY = { 0: 'orange', 1: 'green', 2: 'gray', 3: 'red' }
const dict = useDict('gd_pay_status')
const { list, state, onLoad, onRefresh } = useList('/app/mine/orders')
const showPay = ref(false), cur = ref(null), paying = ref(false)
function pay(o) { cur.value = o; showPay.value = true }
async function doPay(ch) {
  paying.value = true
  try {
    await post(ch === 4 ? `/app/wallet/payCard/${cur.value.orderNo}` : `/app/mine/orders/${cur.value.orderNo}/pay`)
    showPay.value = false; showSuccessToast(ch === 4 ? '余额支付成功' : '支付成功（模拟）'); onRefresh()
  } finally { paying.value = false }
}
</script>
<style scoped>
.r1, .r2 { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
.r1 { margin-bottom: 2px; } .r2 { margin-top: 8px; } .r2 b { font-size: 17px; }
.r3 { text-align: right; margin-top: 8px; }
</style>
