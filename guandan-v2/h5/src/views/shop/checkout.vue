<template>
  <div class="page no-tab" style="padding-bottom:88px">
    <NavBar title="确认订单" />
    <div style="height:10px" />

    <div class="card card-pad addr" @click="$router.push('/shop/address?pick=1')">
      <van-icon name="location" size="22" color="var(--ios-red)" />
      <div v-if="addr" class="amain">
        <div class="ar1"><b>{{ addr.receiver }}</b><span class="caption">{{ addr.phone }}</span><span v-if="addr.isDefault === 1" class="chip red">默认</span></div>
        <div class="caption">{{ [addr.province, addr.city, addr.district].filter(Boolean).join('') }} {{ addr.detail }}</div>
      </div>
      <div v-else class="amain"><b>请选择收货地址</b><div class="footnote">点击添加或选择常用收货地址</div></div>
      <van-icon name="arrow" color="var(--ios-text-3)" />
    </div>

    <div v-if="pv" class="card">
      <div v-for="it in pv.items" :key="it.skuId" class="item">
        <img v-if="it.cover" :src="it.cover" class="thumb" />
        <div v-else class="thumb ph"><van-icon name="bag-o" size="22" /></div>
        <div class="imain">
          <div class="gn ellipsis">{{ it.goodsName }}</div>
          <div class="footnote">{{ it.specName }}</div>
          <div class="ib">
            <b class="price">¥{{ Number(it.price).toFixed(2) }}</b>
            <span class="caption">×{{ it.quantity }}</span>
          </div>
        </div>
      </div>
    </div>

    <van-cell-group v-if="pv" inset style="margin-top:10px">
      <van-cell title="商品金额" :value="'¥' + Number(pv.goodsAmount || 0).toFixed(2)" />
      <van-cell title="运费">
        <template #value>
          <span v-if="Number(pv.freight) === 0" style="color:var(--ios-green)">包邮（满 ¥{{ pv.freeFreight }}）</span>
          <span v-else>¥{{ Number(pv.freight).toFixed(2) }}（满 ¥{{ pv.freeFreight }} 包邮）</span>
        </template>
      </van-cell>
      <van-field v-model="remark" label="买家留言" placeholder="选填，如包装或配送备注" maxlength="120" input-align="right" />
    </van-cell-group>

    <div v-if="pv" class="bar">
      <div class="sum">
        <span class="footnote">共 {{ pv.itemCount }} 件，实付 </span>
        <b class="big-price">¥{{ Number(pv.payAmount || 0).toFixed(2) }}</b>
      </div>
      <van-button round type="primary" :loading="submitting" @click="submitOrder">提交订单</van-button>
    </div>

    <PaySheet v-model:show="payShow" :amount="created?.payAmount" title="供应商城订单支付" :desc="created?.goodsSummary" :loading="paying" @pay="onPay" @update:show="onPayClose" />
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showSuccessToast, showToast } from 'vant'
import { get, post } from '@/api/request'
import NavBar from '@/components/NavBar.vue'
import PaySheet from '@/components/PaySheet.vue'

const route = useRoute(), router = useRouter()
const addr = ref(null), pv = ref(null), remark = ref('')
const submitting = ref(false), paying = ref(false), payShow = ref(false), created = ref(null), paid = ref(false)

function buildBody() {
  if (route.query.skuId) {
    return { items: [{ skuId: Number(route.query.skuId), quantity: Number(route.query.qty || 1) }] }
  }
  const ids = String(route.query.cartIds || '').split(',').map(Number).filter(Boolean)
  return { cartIds: ids }
}

async function loadAddr() {
  const list = (await get('/app/shop/addresses')).data || []
  const picked = Number(sessionStorage.getItem('shop_pick_addr') || 0)
  addr.value = list.find(a => a.id === picked) || list.find(a => a.isDefault === 1) || list[0] || null
}

async function load() {
  await loadAddr()
  const body = buildBody()
  if (!body.items?.length && !body.cartIds?.length) {
    showToast('请选择结算商品')
    return router.replace('/shop')
  }
  pv.value = (await post('/app/shop/orders/preview', body)).data
}

async function submitOrder() {
  if (!addr.value) {
    showToast('请先添加或选择收货地址')
    return router.push('/shop/address?pick=1')
  }
  submitting.value = true
  try {
    const r = await post('/app/shop/orders', { ...buildBody(), addressId: addr.value.id, remark: remark.value.trim() || undefined })
    created.value = r.data
    sessionStorage.removeItem('shop_pick_addr')
    payShow.value = true
  } finally { submitting.value = false }
}

async function onPay(channel) {
  if (!created.value) return
  paying.value = true
  try {
    await post(`/app/shop/orders/${created.value.orderNo}/pay`, null, { params: { channel } })
    paid.value = true
    payShow.value = false
    showSuccessToast('支付成功')
    router.replace('/shop/order/' + created.value.id)
  } finally { paying.value = false }
}

function onPayClose(v) {
  if (!v && created.value && !paid.value) {
    showToast('订单已创建，请在 30 分钟内完成支付')
    router.replace('/shop/order/' + created.value.id)
  }
}

onMounted(load)
</script>
<style scoped>
.addr { display: flex; align-items: center; gap: 12px; }
.amain { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; }
.ar1 { display: flex; align-items: center; gap: 8px; font-size: 15px; }
.item { display: flex; gap: 12px; padding: 12px 16px; position: relative; }
.item + .item::before { content: ''; position: absolute; top: 0; left: 96px; right: 0; border-top: .5px solid var(--ios-sep); }
.thumb { width: 68px; height: 68px; border-radius: 10px; object-fit: cover; flex-shrink: 0; }
.thumb.ph { background: var(--ios-fill); display: flex; align-items: center; justify-content: center; color: var(--ios-text-3); }
.imain { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; }
.gn { font-size: 14px; font-weight: 600; }
.ib { display: flex; justify-content: space-between; align-items: baseline; margin-top: auto; }
.price { color: var(--ios-red); font-variant-numeric: tabular-nums; }
.bar { position: fixed; left: 0; right: 0; bottom: 0; z-index: 20; background: var(--ios-card); border-top: .5px solid var(--ios-sep); padding: 10px 16px calc(10px + env(safe-area-inset-bottom)); display: flex; align-items: center; gap: 12px; }
.sum { flex: 1; }
.big-price { color: var(--ios-red); font-size: 22px; font-variant-numeric: tabular-nums; }
</style>
