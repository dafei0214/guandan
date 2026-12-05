<template>
  <div class="page no-tab">
    <NavBar title="我的陪打预约"><template #right><span class="nav-act" @click="$router.push('/coach')">找陪打</span></template></NavBar>
    <van-tabs v-model:active="tab" sticky shrink color="var(--ios-red)" @change="reset">
      <van-tab v-for="t in TABS" :key="t[0]" :title="t[1]" :name="t[0]" />
    </van-tabs>
    <van-pull-refresh v-model="state.refreshing" @refresh="onRefresh">
      <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="没有更多了" @load="onLoad">
        <div v-for="b in list" :key="b.id" class="card card-pad bk">
          <div class="r1" @click="$router.push('/coach/' + b.coachId)">
            <img :src="b.coachAvatar" class="av" /><b class="ellipsis">{{ b.coachName }}</b>
            <span class="chip" :class="ST[b.status][1]">{{ ST[b.status][0] }}</span>
          </div>
          <div class="info">
            <div><van-icon name="clock-o" /> {{ fmt(b.bookDate, 'M月D日') }} {{ b.startTime }} 起 · {{ b.hours }} 小时</div>
            <div><van-icon name="location-o" /> {{ b.area }}{{ b.address ? ' · ' + b.address : '' }}</div>
          </div>
          <div class="r3"><span class="footnote">{{ b.bookingNo }}</span><b>¥{{ Number(b.amount) }}</b></div>
          <div v-if="b.cancelReason && [4, 5].includes(b.status)" class="footnote">{{ b.status === 5 ? '陪打师未接受' : '取消原因' }}：{{ b.cancelReason }}</div>
          <div v-if="b.rating" class="footnote">我的评价：{{ '★'.repeat(b.rating) }} {{ b.review }}</div>
          <div class="acts">
            <van-button v-if="[0, 1, 2].includes(b.status)" size="small" round plain @click="cancel(b)">取消预约</van-button>
            <van-button v-if="b.status === 0" size="small" round type="primary" @click="payOf(b)">去支付</van-button>
            <van-button v-if="b.status === 2 && started(b)" size="small" round type="primary" @click="finish(b)">确认完成</van-button>
            <van-button v-if="b.status === 3 && !b.rating" size="small" round type="primary" @click="openReview(b)">评价</van-button>
            <van-button v-if="[3, 4, 5].includes(b.status)" size="small" round plain type="primary" @click="$router.push('/coach/' + b.coachId + '/book')">再约一次</van-button>
          </div>
        </div>
        <van-empty v-if="state.finished && !list.length" description="还没有陪打预约">
          <van-button round size="small" type="primary" @click="$router.push('/coach')">去找陪打师</van-button>
        </van-empty>
      </van-list>
    </van-pull-refresh>
    <van-dialog v-model:show="rv.show" title="评价陪打师" show-cancel-button :before-close="submitReview">
      <div style="padding:16px;text-align:center">
        <van-rate v-model="rv.rating" size="28" color="#ff9500" void-color="#ddd" />
        <van-field v-model="rv.review" type="textarea" rows="3" maxlength="300" placeholder="说说这次陪打的感受（选填）" style="margin-top:12px;background:var(--ios-fill);border-radius:10px" />
      </div>
    </van-dialog>
    <PaySheet v-model:show="pay.show" :amount="pay.b?.amount" :title="'陪打预约 · ' + (pay.b?.coachName || '')" :loading="pay.loading" @pay="doPay" />
  </div>
</template>
<script setup>
import { reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { showConfirmDialog, showSuccessToast } from 'vant'
import { post } from '@/api/request'
import { useList } from '@/utils/useList'
import { fmt } from '@/utils'
import NavBar from '@/components/NavBar.vue'
import PaySheet from '@/components/PaySheet.vue'
const ST = { 0: ['待支付', 'orange'], 1: ['待确认', 'blue'], 2: ['已确认', 'green'], 3: ['已完成', 'gray'], 4: ['已取消', 'gray'], 5: ['已拒绝', 'red'] }
const TABS = [['all', '全部'], [1, '待确认'], [2, '已确认'], [3, '已完成'], [4, '已取消']]
const tab = ref('all')
const { list, state, onLoad, onRefresh, reset } = useList('/app/coach/my/bookings', () => ({ status: tab.value === 'all' ? undefined : tab.value }))
const started = b => dayjs(b.bookDate + ' ' + b.startTime).isBefore(dayjs())
async function cancel(b) {
  await showConfirmDialog({ title: '取消预约', message: b.status === 0 ? '确定取消这笔未支付的预约吗？' : `取消后 ¥${Number(b.amount)} 将全额退回，确定取消吗？` })
  const r = await post(`/app/coach/bookings/${b.id}/cancel`, { reason: '会员取消' }); showSuccessToast(r.msg); onRefresh()
}
async function finish(b) {
  await showConfirmDialog({ title: '确认完成', message: '陪打已结束？确认后可以给陪打师评价。' })
  const r = await post(`/app/coach/bookings/${b.id}/finish`); showSuccessToast(r.msg); onRefresh()
}
const rv = reactive({ show: false, b: null, rating: 5, review: '' })
function openReview(b) { Object.assign(rv, { show: true, b, rating: 5, review: '' }) }
async function submitReview(action) {
  if (action !== 'confirm') return true
  try { const r = await post(`/app/coach/bookings/${rv.b.id}/review`, { rating: rv.rating, review: rv.review }); showSuccessToast(r.msg); onRefresh(); return true } catch { return false }
}
const pay = reactive({ show: false, b: null, loading: false })
function payOf(b) { Object.assign(pay, { show: true, b }) }
async function doPay(ch) {
  pay.loading = true
  try { await post(`/app/coach/bookings/${pay.b.bookingNo}/pay?channel=${ch}`); pay.show = false; showSuccessToast('支付成功'); onRefresh() } finally { pay.loading = false }
}
</script>
<style scoped>
.nav-act { color: var(--ios-red); font-size: 15px; }
.bk { display: flex; flex-direction: column; gap: 8px; }
.r1 { display: flex; align-items: center; gap: 10px; } .r1 b { flex: 1; min-width: 0; font-size: 16px; } .r1 .chip { flex-shrink: 0; }
.av { width: 36px; height: 36px; border-radius: 50%; object-fit: cover; }
.info { font-size: 14px; display: flex; flex-direction: column; gap: 4px; color: var(--ios-text-2); }
.r3 { display: flex; justify-content: space-between; align-items: baseline; } .r3 b { color: var(--ios-red); font-size: 18px; }
.acts { display: flex; justify-content: flex-end; gap: 8px; flex-wrap: wrap; } .acts:empty { display: none; }
</style>
