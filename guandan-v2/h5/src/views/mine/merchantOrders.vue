<template>
  <div class="page no-tab">
    <NavBar title="我的订单" />
    <div class="hub-strip">
      <div class="hp" @click="$router.push('/shop/orders')"><van-icon name="logistics" color="#c8102e" /><span>商城订单</span></div>
      <div class="hp" @click="$router.push('/mine/orders')"><van-icon name="vip-card-o" color="#a8742f" /><span>开卡记录</span></div>
      <div class="hp" @click="$router.push('/mine/coach-bookings')"><van-icon name="service-o" color="#5856d6" /><span>陪打预约</span></div>
      <div class="hp" @click="$router.push('/mine/bookings')"><van-icon name="calendar-o" color="#007aff" /><span>牌桌台费</span></div>
    </div>
    <div class="segment" style="margin-top:8px">
      <div :class="{ on: tab === 'm' }" @click="tab = 'm'">商家套餐（{{ mOrders.length }}）</div>
      <div :class="{ on: tab === 'p' }" @click="tab = 'p'">全部支付流水（{{ pOrders.length }}）</div>
    </div>

    <van-pull-refresh v-model="refreshing" @refresh="load">
      <template v-if="tab === 'm'">
        <div v-for="o in mOrders" :key="o.id" class="card card-pad ord">
          <div class="otop">
            <span class="caption ellipsis"><van-icon name="shop-o" /> {{ o.merchantName }}<template v-if="o.baseName && !o.merchantName?.startsWith(o.baseName)"> · {{ o.baseName }}</template></span>
            <span class="chip" :class="MS[o.status]?.[1]">{{ MS[o.status]?.[0] || '未知' }}</span>
          </div>
          <div class="omid">
            <div class="oname">{{ o.goodsName }} <span class="caption">×{{ o.quantity }}</span></div>
            <b class="price">¥{{ Number(o.payAmount ?? o.amount ?? 0).toFixed(2) }}</b>
          </div>
          <div class="footnote">订单号：{{ o.orderNo }} · 下单 {{ fmt(o.createTime, 'MM-DD HH:mm') }}<template v-if="Number(o.discountAmount) > 0"> · 券抵扣 ¥{{ Number(o.discountAmount).toFixed(2) }}</template></div>
          <div v-if="o.status === 1" class="footnote">有效期至 {{ fmt(o.expireTime, 'YYYY-MM-DD') }} · 核销码 <b class="code-sm">{{ o.verifyCode }}</b></div>
          <div v-else-if="o.status === 2" class="footnote">已于 {{ fmt(o.verifyTime, 'MM-DD HH:mm') }} 核销（{{ o.verifyBy || '商家' }}）</div>
          <div v-else-if="o.status === 4 && o.refundReason" class="footnote">退款备注：{{ o.refundReason }}</div>
          <div class="oact">
            <van-button v-if="o.status === 1" size="small" round plain @click="refundMerchant(o)">申请退款</van-button>
            <van-button v-if="o.status === 1" size="small" round type="primary" icon="qr" @click="openCode(o)">出示核销码</van-button>
          </div>
        </div>
        <van-empty v-if="loaded && !mOrders.length" description="暂无商家套餐订单，去周边商家逛逛吧">
          <van-button round size="small" type="primary" @click="$router.push('/mall')">逛周边商家</van-button>
        </van-empty>
      </template>

      <template v-else>
        <div v-for="o in pOrders" :key="o.id" class="card card-pad ord">
          <div class="otop">
            <span class="chip" :class="o.bizType === 1 ? 'blue' : 'orange'">{{ BIZ[o.bizType] || '服务订单' }}</span>
            <span class="chip" :class="PS[o.payStatus]?.[1]" style="margin-left:auto">{{ PS[o.payStatus]?.[0] || '未知' }}</span>
          </div>
          <div class="omid">
            <div class="oname ellipsis">{{ o.bizTitle }}</div>
            <b class="price">¥{{ Number(o.payAmount || 0).toFixed(2) }}</b>
          </div>
          <div class="footnote">
            订单号：{{ o.orderNo }}
            <template v-if="Number(o.discountAmount) > 0"> · 券抵扣 ¥{{ Number(o.discountAmount).toFixed(2) }}</template>
          </div>
          <div v-if="o.transactionId" class="footnote">交易流水：{{ o.transactionId }}</div>
          <div v-if="o.payStatus === 0 && o.expireTime" class="footnote" style="color:var(--ios-orange)">请于 {{ fmt(o.expireTime, 'HH:mm:ss') }} 前完成模拟支付，超时自动释放名额</div>
          <div v-if="o.refundReason" class="footnote">退款备注：{{ o.refundReason }}</div>
          <div class="oact">
            <van-button v-if="o.payStatus === 0" size="small" round type="primary" :loading="busyNo === o.orderNo" @click="doMockPay(o)">立即模拟支付</van-button>
            <van-button v-if="o.payStatus === 1 && o.bizType === 1" size="small" round plain @click="openRefund(o)">赛前申请退款</van-button>
            <van-button v-if="o.bizType === 1" size="small" round plain type="primary" @click="$router.push('/event/' + o.bizId)">查看赛事</van-button>
          </div>
        </div>
        <van-empty v-if="loaded && !pOrders.length" description="暂无支付流水记录" />
      </template>
    </van-pull-refresh>

    <van-popup v-model:show="codePop.show" round closeable style="width:84%;max-width:340px;padding:24px 20px;text-align:center">
      <div class="pop-title">{{ codePop.item?.goodsName }}</div>
      <div class="caption">{{ codePop.item?.merchantName }} · ×{{ codePop.item?.quantity }}</div>
      <img v-if="codePop.qr" :src="codePop.qr" class="qr-img" />
      <div class="big-code">{{ codePop.item?.verifyCode }}</div>
      <div class="footnote" style="margin-bottom:14px">到店向商家或基地馆长出示上方核销码即可完成核销</div>
      <van-button round block plain type="primary" size="small" @click="copy(codePop.item?.verifyCode)">复制核销码</van-button>
    </van-popup>

    <van-dialog v-model:show="refPop.show" title="赛前申请退款" show-cancel-button confirm-button-text="提交申请" :before-close="submitRefund">
      <div style="padding:12px 16px">
        <div class="caption" style="margin-bottom:8px">审核通过后，实付费用及已抵扣优惠券将模拟原路退回，并释放赛事名额。</div>
        <van-field v-model="refPop.reason" type="textarea" rows="3" maxlength="100" placeholder="请填写退款原因（选填）" style="background:var(--ios-fill);border-radius:10px" />
      </div>
    </van-dialog>
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import QRCode from 'qrcode'
import { get, post } from '@/api/request'
import { fmt } from '@/utils'
import NavBar from '@/components/NavBar.vue'

const MS = { 0: ['待支付', 'orange'], 1: ['待核销', 'green'], 2: ['已核销', 'gray'], 3: ['已过期', 'gray'], 4: ['已退款', 'gray'] }
const PS = { 0: ['待支付', 'orange'], 1: ['已支付', 'green'], 2: ['退款审核中', 'orange'], 3: ['已退款', 'gray'], 4: ['超时关闭', 'gray'] }
const BIZ = { 1: '赛事报名', 2: '商家商品', 3: '会员开卡', 4: '陪打预约', 5: '供应商城', 6: '牌桌台费', 7: '储值充值' }

const route = useRoute()
const tab = ref(route.query.tab === 'p' ? 'p' : 'm')
const mOrders = ref([]), pOrders = ref([])
const refreshing = ref(false), loaded = ref(false), busyNo = ref('')
const codePop = reactive({ show: false, item: null, qr: '' })
const refPop = reactive({ show: false, orderNo: '', reason: '' })

async function load() {
  try {
    const [mr, pr] = await Promise.all([
      get('/app/mall/orders', { pageNum: 1, pageSize: 100 }),
      get('/app/v25/my/pay-orders')
    ])
    mOrders.value = (mr.data?.records || []).map(o => ({ ...o, status: st(o) }))
    pOrders.value = pr.data || []
  } finally { refreshing.value = false; loaded.value = true }
}

/** 统一商家订单状态：0待支付 1待核销 2已核销 3已过期 4已退款 */
function st(o) {
  if (o.payStatus === 3 || o.verifyStatus === 2) return 4
  if (o.payStatus !== 1) return 0
  if (o.verifyStatus === 1) return 2
  if (o.expireTime && new Date(o.expireTime.replace(' ', 'T')) < new Date()) return 3
  return 1
}

async function openCode(o) {
  codePop.item = o
  codePop.qr = await QRCode.toDataURL(o.verifyCode, { width: 220, margin: 1 })
  codePop.show = true
}

async function refundMerchant(o) {
  await showConfirmDialog({ title: '申请退款', message: `确定将「${o.goodsName}」（¥${Number(o.payAmount ?? o.amount).toFixed(2)}）原路退款吗？已用优惠券会退回。` })
  const r = await post(`/app/mall/orders/${o.id}/refund`, {})
  showSuccessToast(r.msg)
  load()
}

async function doMockPay(o) {
  await showConfirmDialog({ title: '合规模拟支付', message: `确认支付「${o.bizTitle}」¥${Number(o.payAmount).toFixed(2)}？（当前为演示模拟支付，不产生真实扣款）` })
  busyNo.value = o.orderNo
  try {
    const r = await post(`/app/v25/pay/${o.orderNo}/mock`)
    showSuccessToast(r.msg)
    load()
  } finally { busyNo.value = '' }
}

function openRefund(o) { refPop.orderNo = o.orderNo; refPop.reason = ''; refPop.show = true }
async function submitRefund(action) {
  if (action !== 'confirm') return true
  try {
    const r = await post(`/app/v25/pay/${refPop.orderNo}/refund`, { reason: refPop.reason })
    showSuccessToast(r.msg)
    load()
    return true
  } catch { return false }
}

async function copy(text) {
  if (!text) return
  try { await navigator.clipboard.writeText(text) } catch { /* ignore */ }
  showToast('核销码已复制')
}

onMounted(load)
</script>
<style scoped>
.ord { display: flex; flex-direction: column; gap: 6px; }
.hub-strip { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; padding: 10px 16px 2px; }
.hp { background: var(--ios-card); border-radius: 12px; padding: 10px 4px; display: flex; flex-direction: column; align-items: center; gap: 4px; font-size: 12px; font-weight: 600; }
.otop { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.otop .chip { flex-shrink: 0; white-space: nowrap; }
.omid { display: flex; align-items: baseline; justify-content: space-between; gap: 10px; }
.oname { font-size: 16px; font-weight: 600; flex: 1; min-width: 0; }
.price { font-size: 18px; color: var(--ios-red); font-variant-numeric: tabular-nums; flex-shrink: 0; }
.code-sm { color: var(--ios-text); font-family: ui-monospace, monospace; letter-spacing: 1px; }
.oact { display: flex; justify-content: flex-end; gap: 8px; margin-top: 4px; }
.pop-title { font-size: 17px; font-weight: 700; margin-bottom: 4px; }
.qr-img { width: 190px; height: 190px; margin: 14px auto 8px; border-radius: 12px; display: block; background: #fff; padding: 6px; }
.big-code { font-size: 26px; font-weight: 800; letter-spacing: 3px; font-family: ui-monospace, monospace; color: var(--ios-red); margin-bottom: 6px; }
</style>
