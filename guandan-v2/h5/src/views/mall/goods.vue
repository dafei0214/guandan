<template>
  <div class="page no-tab">
    <NavBar />
    <template v-if="d">
      <div class="cover" :style="g.cover ? { backgroundImage: `url(${g.cover})` } : null"><van-icon v-if="!g.cover" name="gift-o" /></div>
      <div class="card card-pad info">
        <div class="pr"><b>¥{{ Number(g.price) }}</b><del v-if="g.originPrice">¥{{ Number(g.originPrice) }}</del><span class="footnote">已售 {{ g.soldCount || 0 }} · 库存 {{ g.stock }}</span></div>
        <h3>{{ g.name }}</h3>
        <div class="footnote">购买后 {{ g.validDays || 30 }} 天内到店出示核销码使用，未使用可随时退款</div>
      </div>
      <div class="card card-pad shop">
        <span class="logo">{{ m.name.slice(0, 1) }}</span>
        <div class="main"><b>{{ m.name }}</b><div class="footnote">{{ m.address }}</div><div v-if="m.phone" class="footnote">电话 {{ m.phone }}</div></div>
      </div>
      <template v-if="coupons.length">
        <div class="section-title">优惠券 <span class="footnote">不同叠加组可叠加，同组互斥</span></div>
        <div class="card cp-list">
          <div v-for="cp in coupons" :key="cp.id" class="cp-item" @click="toggleCoupon(cp)">
            <div class="cp-l"><div class="cp-nm">{{ cp.name }}</div><div class="footnote">叠加组 {{ cp.stackGroup || 'DEFAULT' }} · {{ fmt(cp.expireTime, 'MM-DD') }} 到期</div></div>
            <b class="cp-v">-¥{{ Number(cp.discountAmount || 0).toFixed(0) }}</b>
            <van-icon :name="sel.includes(cp.id) ? 'checked' : 'circle'" :color="sel.includes(cp.id) ? 'var(--ios-red)' : 'var(--ios-text-3)'" size="20" />
          </div>
        </div>
      </template>
      <div class="section-title">商品说明</div>
      <div class="card card-pad text">{{ g.description || '暂无说明' }}</div>
      <template v-if="d.others?.length">
        <div class="section-title">本店其他商品</div>
        <div class="card">
          <div v-for="o in d.others" :key="o.id" class="ot" @click="$router.replace('/goods/' + o.id)">
            <span class="ellipsis">{{ o.name }}</span><b>¥{{ Number(o.price) }}</b>
          </div>
        </div>
      </template>
      <div style="height:80px" />
      <div class="bottom-bar row">
        <van-stepper v-model="qty" :min="1" :max="Math.max(1, Math.min(10, g.stock))" />
        <van-button round type="primary" :disabled="!g.stock" :loading="creating" style="flex:1" @click="buy">{{ g.stock ? `立即购买 ¥${payTotal}` : '已售罄' }}</van-button>
      </div>
      <PaySheet v-model:show="showPay" :amount="order?.payAmount ?? order?.amount" :title="g.name" :desc="m.name + ' · 到店核销'" :loading="paying" @pay="pay" />
    </template>
  </div>
</template>
<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showSuccessToast, showToast } from 'vant'
import { fmt } from '@/utils'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import NavBar from '@/components/NavBar.vue'
import PaySheet from '@/components/PaySheet.vue'
const route = useRoute(), router = useRouter()
const d = ref(null), qty = ref(1), creating = ref(false), paying = ref(false), showPay = ref(false), order = ref(null)
const g = computed(() => d.value.goods), m = computed(() => d.value.merchant)
const total = computed(() => (Number(g.value.price) * qty.value).toFixed(2).replace(/\.00$/, ''))
const coupons = ref([]), sel = ref([])
const discount = computed(() => {
  const amt = Number(g.value.price) * qty.value
  const sum = sel.value.reduce((a, id) => a + Number(coupons.value.find(x => x.id === id)?.discountAmount || 0), 0)
  return Math.max(0, Math.min(sum, amt - 0.01))
})
const payTotal = computed(() => (Number(g.value.price) * qty.value - discount.value).toFixed(2).replace(/\.00$/, '') + (discount.value > 0 ? `（已减 ${discount.value.toFixed(2).replace(/\.00$/, '')}）` : ''))
function toggleCoupon(cp) {
  const i = sel.value.indexOf(cp.id)
  if (i >= 0) return sel.value.splice(i, 1)
  const grp = cp.stackGroup || 'DEFAULT'
  const same = sel.value.find(id => (coupons.value.find(x => x.id === id)?.stackGroup || 'DEFAULT') === grp)
  if (same) { sel.value = sel.value.filter(id => id !== same); showToast(`同叠加组（${grp}）互斥，已为你切换`) }
  sel.value.push(cp.id)
}
async function load() {
  d.value = (await get('/app/mall/goods/' + route.params.id)).data; qty.value = 1; sel.value = []
  if (getToken()) coupons.value = (await get('/app/v25/my/discount-coupons', {}, { silent: true })).data || []
}
async function buy() {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  creating.value = true
  try { order.value = (await post('/app/mall/orders', { goodsId: g.value.id, quantity: qty.value, couponIds: sel.value })).data; showPay.value = true } finally { creating.value = false }
}
async function pay(ch) {
  paying.value = true
  try {
    await post(`/app/mall/orders/${order.value.orderNo}/pay?channel=${ch}`)
    showPay.value = false; showSuccessToast('支付成功'); router.push('/mine/merchant-orders')
  } finally { paying.value = false }
}
watch(() => route.params.id, v => v && load())
onMounted(load)
</script>
<style scoped>
.cover { aspect-ratio: 16 / 10; background: linear-gradient(135deg, #fff1e0, #ffe0dc) center / cover; display: flex; align-items: center; justify-content: center; font-size: 64px; color: var(--ios-orange); }
.info { margin-top: -18px; position: relative; }
.pr { display: flex; align-items: baseline; gap: 8px; } .pr b { color: var(--ios-red); font-size: 28px; } .pr del { color: var(--ios-text-3); font-size: 14px; } .pr .footnote { margin-left: auto; }
.info h3 { margin: 6px 0; font-size: 19px; }
.shop { display: flex; gap: 12px; align-items: center; }
.logo { width: 44px; height: 44px; border-radius: 12px; background: linear-gradient(135deg, #ff9500, #ff3b30); color: #fff; font-weight: 700; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.main { flex: 1; min-width: 0; }
.text { line-height: 1.65; white-space: pre-wrap; font-size: 15px; }
.ot { display: flex; justify-content: space-between; gap: 10px; padding: 12px 16px; position: relative; font-size: 15px; }
.ot + .ot::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.ot b { color: var(--ios-red); flex-shrink: 0; }
.row { display: flex; align-items: center; gap: 12px; }
.cp-list { padding: 4px 0; }
.cp-item { display: flex; align-items: center; gap: 10px; padding: 10px 16px; position: relative; }
.cp-item + .cp-item::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.cp-l { flex: 1; min-width: 0; } .cp-nm { font-size: 14px; font-weight: 600; }
.cp-v { color: var(--ios-red); font-size: 16px; font-variant-numeric: tabular-nums; }
</style>
