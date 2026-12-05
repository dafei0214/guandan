<template>
  <div class="page no-tab" style="padding-bottom:88px">
    <NavBar title="订单详情" />
    <template v-if="o">
      <div class="status-banner" :class="'s' + o.status">
        <div class="sb-title"><van-icon :name="ST[o.status]?.[2] || 'info-o'" size="22" /> {{ ST[o.status]?.[0] || '未知状态' }}</div>
        <div class="sb-sub">{{ statusHint(o) }}</div>
      </div>

      <div v-if="o.expressNo || o.logistics?.length" class="card card-pad">
        <div class="log-head">
          <van-icon name="logistics" color="var(--ios-red)" size="18" />
          <b>{{ o.expressCompany ? `${o.expressCompany} · ${o.expressNo}` : '订单动态' }}</b>
          <span v-if="o.expressNo" class="copy-btn" @click="copy(o.expressNo, '运单号已复制')">复制</span>
        </div>
        <van-steps direction="vertical" :active="0" active-color="var(--ios-red)">
          <van-step v-for="t in o.logistics" :key="t.id">
            <div class="log-c">{{ t.content }}</div>
            <div class="footnote">{{ fmt(t.traceTime, 'YYYY-MM-DD HH:mm:ss') }}<template v-if="t.location"> · {{ t.location }}</template></div>
          </van-step>
        </van-steps>
      </div>

      <div class="card card-pad addr">
        <van-icon name="location" color="var(--ios-red)" size="20" />
        <div>
          <div class="ar1"><b>{{ o.receiver }}</b><span class="caption">{{ o.receiverPhone }}</span></div>
          <div class="caption">{{ o.receiverAddress }}</div>
        </div>
      </div>

      <div class="card">
        <div v-for="it in o.items || []" :key="it.id" class="item" @click="$router.push('/shop/goods/' + it.goodsId)">
          <img v-if="it.cover" :src="it.cover" class="thumb" />
          <div v-else class="thumb ph"><van-icon name="bag-o" size="22" /></div>
          <div class="imain">
            <div class="gn ellipsis">{{ it.goodsName }}</div>
            <div class="footnote">{{ it.specName }}</div>
            <div class="ib">
              <b class="price">¥{{ Number(it.price || 0).toFixed(2) }}</b>
              <span class="caption">×{{ it.quantity }}</span>
            </div>
          </div>
        </div>
      </div>

      <van-cell-group inset style="margin-top:10px">
        <van-cell title="商品金额" :value="'¥' + Number(o.goodsAmount || 0).toFixed(2)" />
        <van-cell title="运费" :value="Number(o.freight) === 0 ? '包邮' : '¥' + Number(o.freight).toFixed(2)" />
        <van-cell title="实付金额"><template #value><b class="price" style="font-size:17px">¥{{ Number(o.payAmount || 0).toFixed(2) }}</b></template></van-cell>
      </van-cell-group>

      <van-cell-group inset style="margin-top:10px">
        <van-cell title="订单编号" :value="o.orderNo" is-link @click="copy(o.orderNo, '订单号已复制')" />
        <van-cell title="下单时间" :value="fmt(o.createTime, 'YYYY-MM-DD HH:mm:ss')" />
        <van-cell v-if="o.payTime" title="支付时间" :value="fmt(o.payTime, 'YYYY-MM-DD HH:mm:ss')" />
        <van-cell v-if="o.payChannel" title="支付方式" :value="o.payChannel === 4 ? '余额支付' : '微信支付（模拟）'" />
        <van-cell v-if="o.transactionNo" title="交易流水" :value="o.transactionNo" />
        <van-cell v-if="o.remark" title="买家留言" :value="o.remark" />
        <van-cell v-if="o.cancelReason" title="取消/退款说明" :value="o.cancelReason" />
      </van-cell-group>

      <div v-if="o.status === 0 || o.status === 1 || o.status === 2" class="bar">
        <van-button v-if="o.status === 0 || o.status === 1" round plain @click="doCancel">{{ o.status === 0 ? '取消订单' : '取消并退款' }}</van-button>
        <van-button v-if="o.status === 0" round type="primary" style="flex:1" @click="payShow = true">立即支付 ¥{{ Number(o.payAmount).toFixed(2) }}</van-button>
        <van-button v-if="o.status === 2" round type="primary" style="flex:1" @click="doReceive">确认收货</van-button>
      </div>
    </template>

    <PaySheet v-model:show="payShow" :amount="o?.payAmount" title="供应商城订单支付" :desc="o?.goodsSummary" :loading="paying" @pay="onPay" />
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import { get, post } from '@/api/request'
import { fmt } from '@/utils'
import NavBar from '@/components/NavBar.vue'
import PaySheet from '@/components/PaySheet.vue'

const route = useRoute()
const ST = {
  0: ['等待付款', 'orange', 'clock-o'],
  1: ['待发货', 'blue', 'gift-o'],
  2: ['已发货', 'green', 'logistics'],
  3: ['交易完成', 'gray', 'checked'],
  4: ['已取消', 'gray', 'close'],
  5: ['已退款', 'gray', 'replay']
}
const o = ref(null), payShow = ref(false), paying = ref(false)

function statusHint(ord) {
  if (ord.status === 0) return '请在下单后 30 分钟内完成支付，超时将自动关闭并释放库存'
  if (ord.status === 1) return '仓库正在打包配货，发货后将第一时间通知您'
  if (ord.status === 2) return ord.expressCompany ? `已通过 ${ord.expressCompany} 发出，请注意查收` : '商品正在配送途中'
  if (ord.status === 3) return '感谢您的支持，祝您牌运亨通！'
  if (ord.status === 5) return ord.payChannel === 4 ? '款项已退回您的钱包余额' : '款项已按原路退回（模拟）'
  return ord.cancelReason || '订单已关闭'
}

async function load() { o.value = (await get('/app/shop/orders/' + route.params.id)).data }

async function onPay(channel) {
  paying.value = true
  try {
    await post(`/app/shop/orders/${o.value.orderNo}/pay`, null, { params: { channel } })
    payShow.value = false
    showSuccessToast('支付成功')
    load()
  } finally { paying.value = false }
}

async function doCancel() {
  await showConfirmDialog({
    title: o.value.status === 0 ? '取消订单' : '取消并退款',
    message: o.value.status === 0 ? '确定取消该未支付订单吗？' : `确定取消并退回 ¥${Number(o.value.payAmount).toFixed(2)} 吗？`
  })
  await post(`/app/shop/orders/${o.value.id}/cancel`, { reason: '买家主动取消' })
  showSuccessToast(o.value.status === 0 ? '已取消' : '已取消并退款')
  load()
}

async function doReceive() {
  await showConfirmDialog({ title: '确认收货', message: '确认已收到商品并验货无误吗？' })
  await post(`/app/shop/orders/${o.value.id}/receive`)
  showSuccessToast('已确认收货')
  load()
}

async function copy(txt, msg) {
  try { await navigator.clipboard.writeText(txt) } catch { /* ignore */ }
  showToast(msg)
}

onMounted(load)
</script>
<style scoped>
.status-banner { margin: 10px 16px 12px; border-radius: 16px; padding: 18px; color: #fff; background: linear-gradient(135deg,#636366,#48484a); }
.status-banner.s0 { background: linear-gradient(135deg,#ff9500,#ff5e3a); }
.status-banner.s1 { background: linear-gradient(135deg,#007aff,#5856d6); }
.status-banner.s2 { background: linear-gradient(135deg,#34c759,#248a3d); }
.status-banner.s3 { background: linear-gradient(135deg,#30b0c7,#007aff); }
.sb-title { font-size: 20px; font-weight: 700; display: flex; align-items: center; gap: 8px; }
.sb-sub { font-size: 12px; opacity: .9; margin-top: 6px; }
.log-head { display: flex; align-items: center; gap: 6px; margin-bottom: 8px; font-size: 14px; }
.copy-btn { margin-left: auto; color: var(--ios-red); font-size: 12px; font-weight: 600; }
.log-c { font-size: 13px; color: var(--ios-text); margin-bottom: 2px; }
:deep(.van-steps) { background: transparent; padding-left: 26px; }
.addr { display: flex; gap: 10px; align-items: flex-start; }
.ar1 { display: flex; gap: 8px; align-items: baseline; margin-bottom: 3px; }
.item { display: flex; gap: 12px; padding: 12px 16px; position: relative; }
.item + .item::before { content: ''; position: absolute; top: 0; left: 96px; right: 0; border-top: .5px solid var(--ios-sep); }
.thumb { width: 68px; height: 68px; border-radius: 10px; object-fit: cover; flex-shrink: 0; }
.thumb.ph { background: var(--ios-fill); display: flex; align-items: center; justify-content: center; color: var(--ios-text-3); }
.imain { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; }
.gn { font-size: 14px; font-weight: 600; }
.ib { display: flex; justify-content: space-between; margin-top: auto; }
.price { color: var(--ios-red); font-variant-numeric: tabular-nums; }
.bar { position: fixed; left: 0; right: 0; bottom: 0; z-index: 20; background: var(--ios-card); border-top: .5px solid var(--ios-sep); padding: 10px 16px calc(10px + env(safe-area-inset-bottom)); display: flex; gap: 10px; justify-content: flex-end; }
</style>
