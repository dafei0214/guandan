<template>
  <div class="page no-tab" style="padding-bottom:84px">
    <NavBar title="购物车">
      <template #right>
        <span v-if="list.length" class="nav-act" @click="editing = !editing">{{ editing ? '完成' : '管理' }}</span>
      </template>
    </NavBar>

    <van-pull-refresh v-model="refreshing" @refresh="load">
      <div style="height:10px" />
      <div v-if="list.length" class="card">
        <van-swipe-cell v-for="c in list" :key="c.id">
          <div class="row" :class="{ invalid: !c.valid }">
            <van-checkbox :model-value="c.checked === 1" :disabled="!c.valid && !editing" checked-color="var(--ios-red)" @update:model-value="v => toggleItem(c, v)" />
            <img v-if="c.cover" :src="c.cover" class="thumb" @click="$router.push('/shop/goods/' + c.goodsId)" />
            <div v-else class="thumb ph"><van-icon name="bag-o" size="24" /></div>
            <div class="main">
              <div class="gn ellipsis" @click="$router.push('/shop/goods/' + c.goodsId)">{{ c.goodsName }}</div>
              <div class="spec-row">
                <span v-if="c.specName" class="spec">{{ c.specName }}</span>
                <span v-if="!c.valid" class="chip gray">已失效/缺货</span>
              </div>
              <div class="bot">
                <b class="price">¥{{ Number(c.price || 0).toFixed(2) }}</b>
                <van-stepper v-if="c.valid" :model-value="c.quantity" :min="1" :max="Math.max(1, c.stock || 1)" integer button-size="24" @change="v => changeQty(c, v)" />
                <van-button v-else size="mini" round plain @click="removeIds([c.id])">移除</van-button>
              </div>
            </div>
          </div>
          <template #right>
            <van-button square type="danger" text="删除" class="del-btn" @click="removeIds([c.id])" />
          </template>
        </van-swipe-cell>
      </div>

      <van-empty v-if="loaded && !list.length" description="购物车还是空的">
        <van-button round type="primary" size="small" @click="$router.push('/shop')">去逛供应商城</van-button>
      </van-empty>
    </van-pull-refresh>

    <div v-if="list.length" class="bar">
      <van-checkbox :model-value="allChecked" checked-color="var(--ios-red)" @update:model-value="toggleAll">全选</van-checkbox>
      <template v-if="!editing">
        <div class="sum">
          <div class="footnote" v-if="needMore > 0">还差 ¥{{ needMore.toFixed(2) }} 包邮</div>
          <div class="footnote" v-else-if="selectedValid.length" style="color:var(--ios-green)">已享满 ¥{{ freeLine }} 包邮</div>
          <div>合计：<b class="price">¥{{ totalAmount.toFixed(2) }}</b></div>
        </div>
        <van-button round type="primary" :disabled="!selectedValid.length" @click="checkout">去结算({{ totalQty }})</van-button>
      </template>
      <template v-else>
        <div class="sum" />
        <van-button round plain type="danger" :disabled="!selectedAny.length" @click="removeSelected">删除所选({{ selectedAny.length }})</van-button>
      </template>
    </div>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast } from 'vant'
import { del, get, put } from '@/api/request'
import NavBar from '@/components/NavBar.vue'

const router = useRouter()
const list = ref([]), refreshing = ref(false), loaded = ref(false), editing = ref(false), freeLine = ref(199)

const validItems = computed(() => list.value.filter(c => c.valid))
const selectedValid = computed(() => validItems.value.filter(c => c.checked === 1))
const selectedAny = computed(() => list.value.filter(c => c.checked === 1))
const allChecked = computed(() => {
  const pool = editing.value ? list.value : validItems.value
  return pool.length > 0 && pool.every(c => c.checked === 1)
})
const totalQty = computed(() => selectedValid.value.reduce((s, c) => s + (c.quantity || 0), 0))
const totalAmount = computed(() => selectedValid.value.reduce((s, c) => s + Number(c.price || 0) * (c.quantity || 0), 0))
const needMore = computed(() => (selectedValid.value.length ? Math.max(0, freeLine.value - totalAmount.value) : 0))

async function load() {
  try {
    list.value = (await get('/app/shop/cart')).data || []
  } finally { refreshing.value = false; loaded.value = true }
}

async function toggleItem(c, checked) {
  const val = checked ? 1 : 0
  c.checked = val
  await put(`/app/shop/cart/${c.id}`, { checked: val })
}

async function toggleAll(checked) {
  const val = checked ? 1 : 0
  const pool = editing.value ? list.value : validItems.value
  const targets = pool.filter(c => c.checked !== val)
  if (!targets.length) return
  targets.forEach(c => { c.checked = val })
  try {
    await put('/app/shop/cart/check-all', { ids: targets.map(c => c.id), checked: val })
  } catch { load() }
}

async function changeQty(c, val) {
  const q = Number(val)
  if (!q || q === c.quantity) return
  try {
    await put(`/app/shop/cart/${c.id}`, { quantity: q })
    c.quantity = q
  } catch { load() }
}

async function removeIds(ids) {
  if (!ids.length) return
  await del('/app/shop/cart', { ids: ids.join(',') })
  showSuccessToast('已删除')
  load()
}

async function removeSelected() {
  try {
    await showConfirmDialog({ title: '删除商品', message: `确定从购物车移除选中的 ${selectedAny.value.length} 件商品吗？` })
  } catch { return }
  await removeIds(selectedAny.value.map(c => c.id))
}

function checkout() {
  const ids = selectedValid.value.map(c => c.id).join(',')
  router.push({ path: '/shop/checkout', query: { cartIds: ids } })
}

onMounted(async () => {
  load()
  try { freeLine.value = Number((await get('/app/shop/config', null, { silent: true })).data?.freeFreight || 199) } catch { /* ignore */ }
})
</script>
<style scoped>
.nav-act { color: var(--ios-red); font-size: 14px; font-weight: 600; }
.row { display: flex; align-items: center; gap: 10px; padding: 12px 14px; position: relative; }
.row.invalid { opacity: .6; }
:deep(.van-swipe-cell + .van-swipe-cell) .row::before { content: ''; position: absolute; top: 0; left: 44px; right: 0; border-top: .5px solid var(--ios-sep); }
.thumb { width: 76px; height: 76px; border-radius: 10px; object-fit: cover; flex-shrink: 0; }
.thumb.ph { background: var(--ios-fill); display: flex; align-items: center; justify-content: center; color: var(--ios-text-3); }
.main { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 5px; }
.gn { font-size: 14px; font-weight: 600; }
.spec-row { display: flex; align-items: center; gap: 6px; }
.spec { font-size: 11px; color: var(--ios-text-2); background: var(--ios-fill); padding: 2px 8px; border-radius: 6px; }
.bot { display: flex; align-items: center; justify-content: space-between; margin-top: 2px; }
.price { color: var(--ios-red); font-size: 16px; font-variant-numeric: tabular-nums; }
.del-btn { height: 100%; }
.bar { position: fixed; left: 0; right: 0; bottom: 0; z-index: 20; background: var(--ios-card); border-top: .5px solid var(--ios-sep); padding: 8px 16px calc(8px + env(safe-area-inset-bottom)); display: flex; align-items: center; gap: 12px; }
.sum { flex: 1; text-align: right; font-size: 13px; }
</style>
