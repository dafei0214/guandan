<template>
  <div class="page no-tab">
    <NavBar />
    <div class="segment" style="margin-top:12px">
      <div :class="{ on: status === 0 }" @click="change(0)">待到店</div>
      <div :class="{ on: status === null }" @click="change(null)">全部</div>
    </div>
    <van-pull-refresh v-model="state.refreshing" @refresh="onRefresh">
      <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="没有更多了" @load="onLoad">
        <div v-for="b in list" :key="b.id" class="card card-pad bk">
          <div class="top"><b>{{ b.baseName }}</b><span class="chip" :class="BS[b.status][1]">{{ BS[b.status][0] }}</span></div>
          <div class="row"><van-icon name="clock-o" /> {{ friendlyDay(b.bookDate) }} {{ b.slot }}</div>
          <div class="row"><van-icon name="apps-o" /> {{ b.tableName }}<span v-if="b.matchId" class="chip blue" style="margin-left:6px" @click="$router.push('/match/' + b.matchId)">约局锁桌</span></div>
          <div class="footnote">单号 {{ b.bookingNo }}{{ b.cancelReason ? ' · ' + b.cancelReason : '' }}{{ b.checkinTime ? ' · ' + fmt(b.checkinTime, 'HH:mm') + ' 已签到' : '' }}</div>
          <div v-if="b.feeStatus" class="fee">
            <span>台费 {{ b.feeMode === 2 ? b.feeQty + ' 局' : b.feeQty + ' 小时' }} · <b>¥{{ Number(b.feeAmount) }}</b></span>
            <span v-if="b.feeStatus === 1" class="chip orange">待支付</span>
            <span v-else class="chip" :class="b.feeStatus === 4 ? 'gray' : 'green'">{{ FS[b.feeStatus] }}</span>
          </div>
          <div v-if="b.feeStatus === 1" class="acts"><van-button size="small" round type="primary" @click="payFee(b)">支付台费</van-button></div>
          <div v-if="b.status === 0" class="acts">
            <van-button size="small" round plain @click="cancel(b)">取消预约</van-button>
            <van-button size="small" round type="primary" icon="qr" @click="$router.push('/mine/code')">到店出示核销码</van-button>
          </div>
        </div>
        <van-empty v-if="state.finished && !list.length" description="还没有牌桌预约">
          <van-button round type="primary" size="small" @click="$router.push('/bases')">去合作基地订桌</van-button>
        </van-empty>
      </van-list>
    </van-pull-refresh>
    <PaySheet v-model:show="showPay" :amount="cur?.feeAmount" title="支付台费" :desc="cur ? cur.baseName + ' · ' + cur.tableName : ''" :loading="paying" @pay="doPay" />
  </div>
</template>
<script setup>
import { ref } from 'vue'
import dayjs from 'dayjs'
import { showConfirmDialog, showSuccessToast } from 'vant'
import { post } from '@/api/request'
import { useList } from '@/utils/useList'
import { fmt } from '@/utils'
import NavBar from '@/components/NavBar.vue'
import PaySheet from '@/components/PaySheet.vue'
const BS = { 0: ['待到店', 'orange'], 1: ['已到店', 'green'], 2: ['已取消', 'gray'], 3: ['已过期', 'red'] }
const FS = { 2: '已支付', 3: '线下已收', 4: '免收' }
const status = ref(0)
const showPay = ref(false), cur = ref(null), paying = ref(false)
function payFee(b) { cur.value = b; showPay.value = true }
async function doPay(ch) {
  paying.value = true
  try { await post(`/app/booking/${cur.value.id}/fee/pay?channel=${ch}`); showPay.value = false; showSuccessToast('台费已支付'); reset() } finally { paying.value = false }
}
const { list, state, onLoad, onRefresh, reset } = useList('/app/booking/my', () => (status.value === null ? {} : { status: status.value }), 10)
function change(s) { status.value = s; reset() }
const friendlyDay = v => { const d = dayjs(v), n = dayjs(); return d.isSame(n, 'day') ? '今天' : d.isSame(n.add(1, 'day'), 'day') ? '明天' : d.format('M月D日') }
async function cancel(b) {
  await showConfirmDialog({ title: '取消预约', message: `确定取消 ${b.tableName} ${b.slot} 的预约吗？` })
  await post(`/app/booking/${b.id}/cancel`); showSuccessToast('已取消'); reset()
}
</script>
<style scoped>
.bk { display: flex; flex-direction: column; gap: 6px; }
.top { display: flex; justify-content: space-between; align-items: center; }
.row { font-size: 14px; display: flex; align-items: center; gap: 6px; color: var(--ios-text-2); }
.fee { display: flex; justify-content: space-between; align-items: center; font-size: 14px; background: var(--ios-bg); border-radius: 10px; padding: 8px 10px; }
.acts { display: flex; justify-content: flex-end; gap: 8px; margin-top: 4px; }
</style>
