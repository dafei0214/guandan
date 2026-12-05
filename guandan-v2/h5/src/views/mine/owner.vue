<template>
  <div class="page no-tab">
    <NavBar />
    <van-cell-group inset style="margin-top:12px">
      <van-cell title="当前基地" :value="baseName" :is-link="user.ownerBases.length > 1" @click="user.ownerBases.length > 1 && (showBase = true)" />
    </van-cell-group>
    <div class="segment" style="margin-top:12px">
      <div :class="{ on: tab === 'v' }" @click="tab = 'v'">核销</div>
      <div :class="{ on: tab === 'r' }" @click="tab = 'r'; reset()">核销记录</div>
      <div :class="{ on: tab === 'f' }" @click="tab = 'f'">台费</div>
    </div>
    <template v-if="tab === 'v'">
      <div class="card card-pad">
        <div class="caption" style="margin-bottom:8px">输入会员出示的 6 位核销码，或使用扫码枪 / 微信扫一扫识别</div>
        <div class="inp">
          <van-field v-model="code" type="digit" maxlength="6" placeholder="请输入核销码" class="cf" @keyup.enter="lookup" />
          <van-button v-if="canScan" icon="scan" round plain type="primary" @click="scan" />
          <van-button round type="primary" :disabled="code.length < 6" @click="lookup">查询</van-button>
        </div>
        <video v-show="scanning" ref="video" class="video" playsinline muted />
      </div>
      <div class="card card-pad">
        <div class="caption" style="margin-bottom:8px">商家套餐核销（输入顾客出示的核销码，限本基地商家订单）</div>
        <div class="inp">
          <van-field v-model="mcCode" maxlength="16" placeholder="核销码" class="cf" style="font-size:17px;letter-spacing:2px" @keyup.enter="verifyMerchant" />
          <van-button round type="success" :disabled="mcCode.trim().length < 6" :loading="mcBusy" @click="verifyMerchant">核销套餐</van-button>
        </div>
      </div>
      <template v-if="info">
        <div class="section-title">{{ info.member.nickname }} <span class="caption">{{ info.member.phone }}</span></div>
        <div v-if="info.bookings?.length" class="card card-pad bk">
          <div class="caption" style="margin-bottom:6px">今日牌桌预约 · 核销时一并完成到店签到</div>
          <div v-for="b in info.bookings" :key="b.id" class="bk-row" @click="bookingId = bookingId === b.id ? null : b.id">
            <van-checkbox :model-value="bookingId === b.id" icon-size="18" />
            <div class="main"><b>{{ b.tableName }}</b> · {{ b.slot }}<div class="footnote">{{ b.bookingNo }}{{ b.matchId ? ' · 约局锁桌' : '' }}</div></div>
            <van-button v-if="bookingId === b.id" size="small" round plain type="primary" @click.stop="verify({}, '仅签到（不扣次）：' + b.tableName + ' ' + b.slot)">仅签到</van-button>
          </div>
        </div>
        <div v-for="c in info.cards" :key="'c' + c.id" class="card card-pad item">
          <div class="main">
            <b>{{ c.cardName }}</b>
            <div class="footnote" v-if="c.unlimitedFlag === 1 || c.remainTimes >= 9000">卡号 {{ c.cardNo }} · 有效期内不限次（自带茶）· {{ fmt(c.expireTime, 'YYYY-MM-DD') }} 到期</div>
            <div class="footnote" v-else>卡号 {{ c.cardNo }} · 剩余 {{ c.remainTimes }}/{{ c.totalTimes }} 次 · {{ fmt(c.expireTime, 'YYYY-MM-DD') }} 到期</div>
          </div>
          <van-stepper v-if="c.unlimitedFlag !== 1 && c.remainTimes < 9000" v-model="times[c.id]" :min="1" :max="c.remainTimes" integer button-size="24" />
          <van-button size="small" round type="primary" @click="verify({ memberCardId: c.id, times: (c.unlimitedFlag === 1 || c.remainTimes >= 9000) ? 1 : (times[c.id] || 1) }, (c.unlimitedFlag === 1 || c.remainTimes >= 9000) ? `${c.cardName} 到场登记（不限次）` : `${c.cardName} 扣减 ${times[c.id] || 1} 次`)">{{ (c.unlimitedFlag === 1 || c.remainTimes >= 9000) ? '签到' : '核销' }}</van-button>
        </div>
        <div v-for="c in info.coupons" :key="'q' + c.id" class="card card-pad item">
          <div class="main"><b>{{ c.couponName }}</b><div class="footnote">抵扣 {{ c.freeTimes }} 次 · {{ fmt(c.expireTime, 'YYYY-MM-DD') }} 到期</div></div>
          <van-button size="small" round type="danger" plain @click="verify({ couponId: c.id }, '使用 ' + c.couponName)">用券</van-button>
        </div>
        <van-empty v-if="!info.cards.length && !info.coupons.length" description="该会员在本基地暂无可用会员卡或优惠券" />
      </template>
    </template>
    <OwnerFees v-else-if="tab === 'f'" :base-id="baseId" />
    <van-pull-refresh v-else v-model="state.refreshing" @refresh="onRefresh">
      <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="没有更多了" @load="onLoad">
        <div class="card">
          <div v-for="r in list" :key="r.id" class="rec">
            <div class="main"><div class="ellipsis">{{ r.memberName }} · {{ r.verifyType === 1 ? '会员卡' : '优惠券' }}</div><div class="footnote">{{ fmt(r.createTime) }} · {{ r.remark }}</div></div>
            <b>-{{ r.times }} 次</b>
          </div>
        </div>
        <van-empty v-if="state.finished && !list.length" description="暂无核销记录" />
      </van-list>
    </van-pull-refresh>
    <van-popup v-model:show="showBase" round position="bottom">
      <van-picker title="选择基地" :columns="user.ownerBases.map(b => ({ text: b.name, value: b.id }))" @confirm="({ selectedValues }) => { baseId = selectedValues[0]; showBase = false; info = null }" @cancel="showBase = false" />
    </van-popup>
  </div>
</template>
<script setup>
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import { post } from '@/api/request'
import { useList } from '@/utils/useList'
import { fmt } from '@/utils'
import { useUserStore } from '@/store/user'
import NavBar from '@/components/NavBar.vue'
import OwnerFees from '@/components/OwnerFees.vue'
const user = useUserStore()
const bookingId = ref(null), baseId = ref(null), showBase = ref(false), tab = ref('v'), code = ref(''), info = ref(null), times = reactive({})
const mcCode = ref(''), mcBusy = ref(false)
async function verifyMerchant() {
  const c = mcCode.value.trim().toUpperCase().replace(/^GOODS:/, '').replace(/\s/g, '')
  if (!c) return
  await showConfirmDialog({ title: '确认核销商家套餐', message: `确定核销订单码【${c}】吗？` })
  mcBusy.value = true
  try {
    const r = await post('/app/owner/goods-verify', { baseId: baseId.value, code: c })
    showSuccessToast(`已核销：${r.data?.goodsName || c}`)
    mcCode.value = ''
  } finally { mcBusy.value = false }
}
const baseName = computed(() => user.ownerBases.find(b => b.id === baseId.value)?.name || '—')
const { list, state, onLoad, onRefresh, reset } = useList('/app/owner/records', () => ({ baseId: baseId.value }), 15)
async function lookup() {
  if (!baseId.value) return showToast('您还不是任何基地的负责人')
  info.value = (await post('/app/owner/lookup', { code: code.value, baseId: baseId.value })).data
  bookingId.value = info.value.bookings?.[0]?.id || null
}
async function verify(body, desc) {
  await showConfirmDialog({ title: '确认核销', message: `${info.value.member.nickname}：${desc}${bookingId.value && (body.memberCardId || body.couponId) ? '，并完成到店签到' : ''}` })
  const r = await post('/app/owner/verify', { ...body, code: code.value, baseId: baseId.value, bookingId: bookingId.value })
  showSuccessToast(r.msg); info.value = null; code.value = ''; bookingId.value = null
}
/* 浏览器原生扫码（支持 BarcodeDetector 的设备）；小程序版使用 wx.scanCode */
const canScan = typeof window !== 'undefined' && 'BarcodeDetector' in window && !!navigator.mediaDevices
const video = ref(null), scanning = ref(false)
let stream, raf
async function scan() {
  try {
    stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } })
    video.value.srcObject = stream; await video.value.play(); scanning.value = true
    const det = new window.BarcodeDetector({ formats: ['qr_code'] })
    const tick = async () => {
      const r = await det.detect(video.value).catch(() => [])
      if (r.length) { code.value = r[0].rawValue.replace('GDVERIFY:', ''); stop(); lookup() } else raf = requestAnimationFrame(tick)
    }
    tick()
  } catch { showToast('无法打开摄像头，请手动输入核销码') }
}
function stop() { scanning.value = false; cancelAnimationFrame(raf); stream?.getTracks().forEach(t => t.stop()) }
onMounted(async () => { if (!user.ownerBases.length) await user.load(); baseId.value = user.ownerBases[0]?.id || null })
onUnmounted(stop)
</script>
<style scoped>
.inp { display: flex; gap: 8px; align-items: center; }
.cf { flex: 1; background: var(--ios-fill); border-radius: 10px; padding: 8px 12px; font-size: 20px; letter-spacing: 3px; }
.video { width: 100%; border-radius: 12px; margin-top: 10px; }
.bk-row { display: flex; align-items: center; gap: 10px; padding: 6px 0; }
.item { display: flex; align-items: center; gap: 10px; } .main { flex: 1; min-width: 0; }
.rec { display: flex; align-items: center; gap: 10px; padding: 12px 16px; position: relative; }
.rec + .rec::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
</style>
