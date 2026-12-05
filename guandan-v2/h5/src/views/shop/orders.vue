<template>
  <div class="page no-tab">
    <NavBar title="商城订单" />
    <van-tabs v-model:active="status" sticky offset-top="46" color="var(--ios-red)" title-active-color="var(--ios-red)" @change="reset">
      <van-tab title="全部" name="all" />
      <van-tab title="待支付" name="0" />
      <van-tab title="待发货" name="1" />
      <van-tab title="已发货" name="2" />
      <van-tab title="已完成" name="3" />
      <van-tab title="已取消" name="4" />
      <van-tab title="已退款" name="5" />
    </van-tabs>

    <van-pull-refresh v-model="state.refreshing" @refresh="onRefresh">
      <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="没有更多订单了" @load="onLoad">
        <div style="height:10px" />
        <div v-for="o in list" :key="o.id" class="card card-pad ocard" @click="$router.push('/shop/order/' + o.id)">
          <div class="otop">
            <span class="footnote">{{ o.orderNo }}</span>
            <span class="chip" :class="ST[o.status]?.[1]">{{ ST[o.status]?.[0] || '未知' }}</span>
          </div>
          <div v-for="it in (o.items || []).slice(0, 3)" :key="it.id" class="it">
            <img v-if="it.cover" :src="it.cover" class="thumb" />
            <div v-else class="thumb ph"><van-icon name="bag-o" size="20" /></div>
            <div class="imain">
              <div class="gn ellipsis">{{ it.goodsName }}</div>
              <div class="footnote">{{ it.specName }} · ×{{ it.quantity }}</div>
            </div>
            <span class="caption">¥{{ Number(it.amount || 0).toFixed(2) }}</span>
          </div>
          <div v-if="(o.items || []).length > 3" class="footnote" style="text-align:center">共 {{ o.items.length }} 种商品，点击查看全部</div>
          <div class="osum">
            <span class="footnote">{{ fmt(o.createTime, 'MM-DD HH:mm') }} · 共 {{ o.itemCount }} 件</span>
            <span>实付 <b class="price">¥{{ Number(o.payAmount || 0).toFixed(2) }}</b></span>
          </div>
          <div v-if="o.status === 0 || o.status === 1 || o.status === 2" class="oact" @click.stop>
            <van-button v-if="o.status === 0 || o.status === 1" size="small" round plain @click="doCancel(o)">{{ o.status === 0 ? '取消订单' : '取消并退款' }}</van-button>
            <van-button v-if="o.status === 0" size="small" round type="primary" @click="openPay(o)">立即支付</van-button>
            <van-button v-if="o.status === 2" size="small" round plain @click="$router.push('/shop/order/' + o.id)">查看物流</van-button>
            <van-button v-if="o.status === 2" size="small" round type="primary" @click="doReceive(o)">确认收货</van-button>
          </div>
        </div>
        <van-empty v-if="state.finished && !list.length" description="暂无商城订单">
          <van-button round type="primary" size="small" @click="$router.push('/shop')">去逛供应商城</van-button>
        </van-empty>
      </van-list>
    </van-pull-refresh>

    <PaySheet v-model:show="payShow" :amount="payOrd?.payAmount" title="供应商城订单支付" :desc="payOrd?.goodsSummary" :loading="paying" @pay="onPay" />
  </div>
</template>
<script setup>
import { ref } from 'vue'
import { useRoute } from 'vue-router'
import { showConfirmDialog, showSuccessToast } from 'vant'
import { post } from '@/api/request'
import { useList } from '@/utils/useList'
import { fmt } from '@/utils'
import NavBar from '@/components/NavBar.vue'
import PaySheet from '@/components/PaySheet.vue'

const route = useRoute()
const ST = { 0: ['待支付', 'orange'], 1: ['待发货', 'blue'], 2: ['已发货', 'green'], 3: ['已完成', 'gray'], 4: ['已取消', 'gray'], 5: ['已退款', 'gray'] }
const status = ref(route.query.status != null ? String(route.query.status) : 'all')
const payShow = ref(false), payOrd = ref(null), paying = ref(false)

const { list, state, onLoad, onRefresh, reset } = useList('/app/shop/orders', () => ({
  status: status.value === 'all' ? undefined : Number(status.value)
}), 10)

function openPay(o) { payOrd.value = o; payShow.value = true }
async function onPay(channel) {
  if (!payOrd.value) return
  paying.value = true
  try {
    await post(`/app/shop/orders/${payOrd.value.orderNo}/pay`, null, { params: { channel } })
    payShow.value = false
    showSuccessToast('支付成功')
    reset()
  } finally { paying.value = false }
}

async function doCancel(o) {
  await showConfirmDialog({
    title: o.status === 0 ? '取消订单' : '取消并退款',
    message: o.status === 0 ? '确定取消该未支付订单吗？库存将自动释放。' : `确定取消并原路退回 ¥${Number(o.payAmount).toFixed(2)} 吗？`
  })
  await post(`/app/shop/orders/${o.id}/cancel`, { reason: '买家主动取消' })
  showSuccessToast(o.status === 0 ? '订单已取消' : '已取消并退款')
  reset()
}

async function doReceive(o) {
  await showConfirmDialog({ title: '确认收货', message: '确认已收到商品并验货无误吗？' })
  await post(`/app/shop/orders/${o.id}/receive`)
  showSuccessToast('已确认收货')
  reset()
}
</script>
<style scoped>
.ocard { display: flex; flex-direction: column; gap: 10px; }
.otop { display: flex; align-items: center; justify-content: space-between; }
.it { display: flex; align-items: center; gap: 10px; }
.thumb { width: 56px; height: 56px; border-radius: 8px; object-fit: cover; flex-shrink: 0; }
.thumb.ph { background: var(--ios-fill); display: flex; align-items: center; justify-content: center; color: var(--ios-text-3); }
.imain { flex: 1; min-width: 0; }
.gn { font-size: 14px; font-weight: 600; margin-bottom: 2px; }
.osum { display: flex; align-items: baseline; justify-content: space-between; padding-top: 8px; border-top: .5px solid var(--ios-sep); font-size: 13px; }
.price { color: var(--ios-red); font-size: 16px; font-variant-numeric: tabular-nums; }
.oact { display: flex; justify-content: flex-end; gap: 8px; }
</style>
