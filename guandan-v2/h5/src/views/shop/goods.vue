<template>
  <div class="page no-tab" style="padding-bottom:84px">
    <NavBar title="商品详情" />
    <template v-if="g">
      <van-swipe class="gallery" indicator-color="#ff3b30">
        <van-swipe-item v-for="(img, idx) in gallery" :key="idx" @click="previewImg(idx)">
          <img :src="img" class="gal-img" />
        </van-swipe-item>
        <van-swipe-item v-if="!gallery.length">
          <div class="gal-empty"><van-icon name="bag-o" size="64" color="var(--ios-text-3)" /></div>
        </van-swipe-item>
      </van-swipe>

      <div class="card card-pad info">
        <div class="price-row">
          <b class="price">¥{{ Number(curSku?.price ?? g.price ?? 0).toFixed(2) }}</b>
          <del v-if="g.originPrice && Number(g.originPrice) > Number(curSku?.price ?? g.price)">¥{{ Number(g.originPrice).toFixed(2) }}</del>
          <span v-if="TAG_MAP[g.tag]" class="chip" :class="TAG_MAP[g.tag][1]" style="margin-left:8px">{{ TAG_MAP[g.tag][0] }}</span>
          <span class="footnote ml">已售 {{ g.soldCount || 0 }}{{ g.unit || '件' }}</span>
        </div>
        <div class="title">{{ g.name }}</div>
        <div v-if="g.subtitle" class="caption">{{ g.subtitle }}</div>
        <div class="perks">
          <span><van-icon name="passed" color="#34c759" /> 平台自营</span>
          <span><van-icon name="passed" color="#34c759" /> 满 ¥{{ freeFreight }} 包邮</span>
          <span><van-icon name="passed" color="#34c759" /> 余额/微信支付</span>
        </div>
      </div>

      <van-cell-group inset style="margin-top:10px">
        <van-cell title="选择规格" is-link :value="curSku ? `${curSku.specName} · ×${qty}` : '请选择'" @click="openSku('both')" />
        <van-cell title="商品分类" :value="g.categoryName || '掼蛋用品'" />
        <van-cell title="当前库存" :value="(curSku ? curSku.stock : g.stock) + ' ' + (g.unit || '件')" />
      </van-cell-group>

      <div class="section-title">商品详情</div>
      <div class="card card-pad detail-body">
        <div v-if="g.detail" class="detail-text">{{ g.detail }}</div>
        <div v-else class="caption">平台官方严选掼蛋比赛级用品，支持基地团购及个人下单，发货后可在订单详情查看实时物流轨迹。</div>
        <img v-for="(img, idx) in gallery" :key="'d' + idx" :src="img" class="detail-img" @click="previewImg(idx)" />
      </div>

      <div class="bottom-bar">
        <div class="icon-btn" @click="$router.push('/shop')"><van-icon name="shop-o" size="20" /><span>商城</span></div>
        <div class="icon-btn" @click="goAuth('/shop/cart')">
          <van-badge :content="cartCount || ''" max="99"><van-icon name="shopping-cart-o" size="20" /></van-badge>
          <span>购物车</span>
        </div>
        <van-button round plain type="primary" class="act-btn" :disabled="totalStock <= 0" @click="openSku('cart')">加入购物车</van-button>
        <van-button round type="primary" class="act-btn" :disabled="totalStock <= 0" @click="openSku('buy')">{{ totalStock > 0 ? '立即购买' : '已售罄' }}</van-button>
      </div>

      <van-popup v-model:show="skuPop" position="bottom" round closeable>
        <div class="sku-box">
          <div class="sku-head">
            <img v-if="curSku?.image || g.cover" :src="curSku?.image || g.cover" class="sku-thumb" />
            <div v-else class="sku-thumb ph"><van-icon name="bag-o" size="28" /></div>
            <div>
              <b class="price">¥{{ Number(curSku?.price ?? g.price ?? 0).toFixed(2) }}</b>
              <div class="footnote">库存 {{ curSku?.stock ?? 0 }} {{ g.unit || '件' }}</div>
              <div class="caption">已选：{{ curSku?.specName || '请选择规格' }}</div>
            </div>
          </div>

          <div class="sku-label">规格</div>
          <div class="sku-list">
            <div v-for="s in g.skus || []" :key="s.id" class="sku-item" :class="{ on: selSkuId === s.id, dis: (s.stock || 0) <= 0 }" @click="(s.stock || 0) > 0 && pickSku(s)">
              {{ s.specName }}
              <span v-if="(s.stock || 0) <= 0" class="footnote">(缺货)</span>
            </div>
          </div>

          <div class="qty-row">
            <span>购买数量</span>
            <van-stepper v-model="qty" :min="1" :max="Math.max(1, curSku?.stock || 1)" integer />
          </div>

          <div class="sku-acts">
            <van-button v-if="mode === 'both' || mode === 'cart'" round :plain="mode === 'both'" type="primary" block :loading="busy" @click="doAddCart">加入购物车</van-button>
            <van-button v-if="mode === 'both' || mode === 'buy'" round type="primary" block @click="doBuyNow">立即购买</van-button>
          </div>
        </div>
      </van-popup>
    </template>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showImagePreview, showSuccessToast, showToast } from 'vant'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import NavBar from '@/components/NavBar.vue'

const route = useRoute(), router = useRouter()
const TAG_MAP = { 1: ['山城IP', 'red'], 2: ['新品', 'green'], 3: ['热卖', 'orange'] }
const g = ref(null), selSkuId = ref(null), qty = ref(1), skuPop = ref(false), mode = ref('both'), busy = ref(false)
const cartCount = ref(0), freeFreight = ref('199')

const gallery = computed(() => {
  if (!g.value) return []
  const arr = []
  if (g.value.cover) arr.push(g.value.cover)
  const raw = (g.value.images || '').trim()
  if (raw) {
    try {
      const parsed = raw.startsWith('[') ? JSON.parse(raw) : raw.split(',')
      parsed.map(s => String(s).trim()).filter(Boolean).forEach(u => { if (!arr.includes(u)) arr.push(u) })
    } catch { raw.split(',').map(s => s.trim()).filter(Boolean).forEach(u => { if (!arr.includes(u)) arr.push(u) }) }
  }
  return arr
})
const curSku = computed(() => (g.value?.skus || []).find(s => s.id === selSkuId.value) || g.value?.skus?.[0] || null)
const totalStock = computed(() => (g.value?.skus || []).reduce((a, b) => a + (b.stock || 0), 0) || g.value?.stock || 0)

function pickSku(s) { selSkuId.value = s.id; if (qty.value > s.stock) qty.value = Math.max(1, s.stock) }
function previewImg(i) { if (gallery.value.length) showImagePreview({ images: gallery.value, startPosition: i }) }
function goAuth(p) { router.push(getToken() ? p : { path: '/login', query: { redirect: p } }) }
function openSku(m) { mode.value = m; skuPop.value = true }

async function doAddCart() {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  if (!curSku.value || curSku.value.stock <= 0) return showToast('请选择有货规格')
  busy.value = true
  try {
    await post('/app/shop/cart', { skuId: curSku.value.id, quantity: qty.value })
    showSuccessToast('已加入购物车')
    skuPop.value = false
    cartCount.value = (await get('/app/shop/cart/count', null, { silent: true })).data || cartCount.value + qty.value
  } finally { busy.value = false }
}

function doBuyNow() {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  if (!curSku.value || curSku.value.stock <= 0) return showToast('请选择有货规格')
  skuPop.value = false
  router.push({ path: '/shop/checkout', query: { skuId: curSku.value.id, qty: qty.value } })
}

onMounted(async () => {
  const r = await get('/app/shop/goods/' + route.params.id)
  g.value = r.data
  const firstAvail = (g.value.skus || []).find(s => (s.stock || 0) > 0) || g.value.skus?.[0]
  if (firstAvail) selSkuId.value = firstAvail.id
  try { freeFreight.value = (await get('/app/shop/config', null, { silent: true })).data?.freeFreight || '199' } catch { /* ignore */ }
  if (getToken()) {
    try { cartCount.value = (await get('/app/shop/cart/count', null, { silent: true })).data || 0 } catch { /* ignore */ }
  }
})
</script>
<style scoped>
.gallery { width: 100%; aspect-ratio: 1 / 1; background: var(--ios-card); }
.gal-img { width: 100%; height: 100%; object-fit: cover; display: block; }
.gal-empty { width: 100%; height: 100%; display: flex; align-items: center; justify-content: center; background: var(--ios-fill); }
.info { margin-top: 12px; display: flex; flex-direction: column; gap: 6px; }
.price-row { display: flex; align-items: baseline; }
.price { color: var(--ios-red); font-size: 26px; font-weight: 800; font-variant-numeric: tabular-nums; }
.price-row del { color: var(--ios-text-3); font-size: 13px; margin-left: 6px; }
.ml { margin-left: auto; }
.title { font-size: 18px; font-weight: 700; line-height: 1.4; }
.perks { display: flex; flex-wrap: wrap; gap: 12px; padding-top: 8px; border-top: .5px solid var(--ios-sep); font-size: 12px; color: var(--ios-text-2); }
.detail-body { display: flex; flex-direction: column; gap: 10px; }
.detail-text { font-size: 14px; line-height: 1.7; white-space: pre-wrap; color: var(--ios-text); }
.detail-img { width: 100%; border-radius: 10px; display: block; }
.bottom-bar { position: fixed; left: 0; right: 0; bottom: 0; z-index: 20; background: var(--ios-card); border-top: .5px solid var(--ios-sep); padding: 8px 12px calc(8px + env(safe-area-inset-bottom)); display: flex; align-items: center; gap: 10px; }
.icon-btn { display: flex; flex-direction: column; align-items: center; font-size: 10px; color: var(--ios-text-2); min-width: 42px; gap: 2px; }
.act-btn { flex: 1; height: 40px; }
.sku-box { padding: 18px 18px calc(18px + env(safe-area-inset-bottom)); }
.sku-head { display: flex; gap: 12px; align-items: center; margin-bottom: 16px; }
.sku-thumb { width: 76px; height: 76px; border-radius: 12px; object-fit: cover; flex-shrink: 0; }
.sku-thumb.ph { background: var(--ios-fill); display: flex; align-items: center; justify-content: center; color: var(--ios-text-3); }
.sku-label { font-size: 13px; font-weight: 600; margin-bottom: 8px; }
.sku-list { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 18px; }
.sku-item { padding: 7px 14px; border-radius: 10px; font-size: 13px; background: var(--ios-fill); color: var(--ios-text); border: 1px solid transparent; }
.sku-item.on { background: rgba(255,59,48,.1); color: var(--ios-red); border-color: var(--ios-red); font-weight: 600; }
.sku-item.dis { opacity: .45; }
.qty-row { display: flex; align-items: center; justify-content: space-between; padding: 12px 0; border-top: .5px solid var(--ios-sep); margin-bottom: 14px; font-size: 14px; font-weight: 600; }
.sku-acts { display: flex; gap: 10px; }
</style>
