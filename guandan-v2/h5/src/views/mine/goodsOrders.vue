<template>
  <div class="page no-tab">
    <NavBar><template #right><span class="nav-act" @click="$router.push('/mall')">逛商城</span></template></NavBar>
    <div style="height:10px" />
    <van-pull-refresh v-model="state.refreshing" @refresh="onRefresh">
      <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="没有更多了" @load="onLoad">
        <div v-for="o in list" :key="o.id" class="card card-pad">
          <div class="r1"><b class="ellipsis">{{ o.goodsName }} × {{ o.quantity }}</b><span class="chip" :class="tag(o)[1]">{{ tag(o)[0] }}</span></div>
          <div class="caption">{{ o.merchantName }}</div>
          <div v-if="o.payStatus === 1 && o.verifyStatus === 0" class="code" @click="cur = o">
            <div><div class="footnote">核销码（到店出示）</div><b>{{ o.verifyCode.replace(/(\d{4})(\d{4})/, '$1 $2') }}</b></div>
            <van-icon name="qr" size="34" />
          </div>
          <div class="r2"><span class="footnote">{{ fmt(o.payTime || o.createTime) }}{{ o.expireTime && o.verifyStatus === 0 && o.payStatus === 1 ? ' · ' + fmt(o.expireTime, 'M月D日') + '前有效' : '' }}</span><b>¥{{ Number(o.amount) }}</b></div>
          <div v-if="o.payStatus === 3" class="footnote">已退款{{ o.refundReason ? '：' + o.refundReason : '' }}</div>
          <div v-if="o.payStatus === 1 && o.verifyStatus === 0" class="r3"><van-button size="small" round plain @click="refund(o)">申请退款</van-button></div>
        </div>
        <van-empty v-if="state.finished && !list.length" description="还没有商品订单">
          <van-button round type="primary" size="small" @click="$router.push('/mall')">去周边商家看看</van-button>
        </van-empty>
      </van-list>
    </van-pull-refresh>
    <van-popup :show="!!cur" round closeable @update:show="v => !v && (cur = null)">
      <div v-if="cur" class="qr">
        <div class="caption">{{ cur.merchantName }}</div>
        <b>{{ cur.goodsName }} × {{ cur.quantity }}</b>
        <img :src="qrUrl" alt="核销码" />
        <div class="big">{{ cur.verifyCode.replace(/(\d{4})(\d{4})/, '$1 $2') }}</div>
        <div class="footnote">请向店员出示，核销后即完成消费</div>
      </div>
    </van-popup>
  </div>
</template>
<script setup>
import { ref, watch } from 'vue'
import QRCode from 'qrcode'
import { showConfirmDialog, showSuccessToast } from 'vant'
import { post } from '@/api/request'
import { useList } from '@/utils/useList'
import { fmt } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const cur = ref(null)
const { list, state, onLoad, onRefresh } = useList('/app/mall/orders')
const tag = o => o.payStatus === 3 ? ['已退款', 'gray'] : o.verifyStatus === 1 ? ['已核销', 'green'] : o.verifyStatus === 2 ? ['已退款', 'gray'] : ['待使用', 'orange']
const qrUrl = ref('')
watch(cur, async o => { qrUrl.value = o ? await QRCode.toDataURL('GOODS:' + o.verifyCode, { margin: 1, width: 400 }) : '' })
async function refund(o) {
  await showConfirmDialog({ title: '申请退款', message: `退款 ¥${Number(o.amount)} 将原路退回（余额支付退回余额），确定吗？` })
  const r = await post(`/app/mall/orders/${o.id}/refund`, {}); showSuccessToast(r.msg); onRefresh()
}
</script>
<style scoped>
.nav-act { color: var(--ios-red); font-size: 15px; }
.r1, .r2 { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
.r2 { margin-top: 8px; } .r2 b { font-size: 17px; }
.r3 { text-align: right; margin-top: 8px; }
.code { display: flex; justify-content: space-between; align-items: center; margin-top: 10px; padding: 10px 12px; border-radius: 10px; background: var(--ios-bg); }
.code b { font-size: 22px; letter-spacing: 2px; font-variant-numeric: tabular-nums; }
.qr { padding: 28px 28px 22px; text-align: center; width: 270px; }
.qr img { width: 180px; height: 180px; margin: 12px auto 6px; display: block; }
.big { font-size: 26px; font-weight: 700; letter-spacing: 3px; margin-bottom: 6px; }
</style>
