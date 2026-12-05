<template>
  <div class="shop-page">
    <!-- 顶部品牌 Banner（借鉴截图2：左上悬浮掼豆胶囊 + 居中大标题） -->
    <div class="shop-banner">
      <div class="bn-top">
        <button type="button" class="back-btn" @click="$router.back()"><van-icon name="arrow-left" size="18" /></button>
        <div class="bean-pill" @click="goAuth('/mine/tasks')">
          <van-icon name="gold-coin" color="#f59e0b" size="15" />
          <span>掼豆：<b>{{ home.memberBeans ?? 0 }}</b></span>
        </div>
        <div class="bn-acts">
          <van-badge :content="cartCount || ''" max="99">
            <button type="button" class="ic-btn" @click="goAuth('/shop/cart')"><van-icon name="shopping-cart-o" size="19" /></button>
          </van-badge>
          <button type="button" class="ic-btn" @click="goAuth('/shop/orders')"><van-icon name="orders-o" size="19" /></button>
        </div>
      </div>
      <div class="bn-main">
        <img src="/logo.png" alt="山城约掼" class="bn-logo" />
        <div>
          <h1 class="bn-title">山城约掼周边商城</h1>
          <div class="bn-sub">满 ¥{{ home.freeFreight }} 包邮 · {{ home.beanRate || 10 }} 掼豆可抵 ¥1 · 正品直发</div>
        </div>
      </div>
      <div class="bn-search">
        <van-icon name="search" size="15" color="#64748b" />
        <input v-model.trim="keyword" type="search" placeholder="搜索赛事门票、掼蛋牌具、美食套餐、IP周边..." @input="onSearchInput" @keyup.enter="loadGoods" />
        <van-icon v-if="keyword" name="clear" size="15" color="#94a3b8" @click="keyword = ''; loadGoods()" />
      </div>
    </div>

    <!-- 双栏布局（借鉴截图2：左侧竖向分类栏 + 右侧快速加购/立即购卡片流） -->
    <div class="split">
      <aside class="side-nav">
        <div v-for="item in navItems" :key="item.key" class="nav-it" :class="{ active: activeKey === item.key }" @click="selectNav(item.key)">
          <span>{{ item.label }}</span>
        </div>
      </aside>

      <main class="goods-pane">
        <div class="pane-hd">
          <span class="pane-title">{{ activeLabel }}</span>
          <div class="pane-sort">
            <span :class="{ on: sort === 'default' }" @click="setSort('default')">综合</span>
            <span :class="{ on: sort === 'sales' }" @click="setSort('sales')">销量</span>
            <span :class="{ on: sort === 'priceAsc' }" @click="setSort('priceAsc')">价格↑</span>
          </div>
        </div>

        <van-loading v-if="loading" size="24" vertical style="padding:48px 0">加载商品中...</van-loading>
        <template v-else-if="goods.length">
          <div v-for="g in goods" :key="g.id" class="g-row" @click="$router.push('/shop/goods/' + g.id)">
            <div class="g-thumb" :style="g.cover ? { backgroundImage: `url(${g.cover})` } : null">
              <van-icon v-if="!g.cover" name="bag-o" size="30" color="#94a3b8" />
              <span v-if="g.fulfillType === 3" class="f-tag ticket">赛事门票</span>
              <span v-else-if="g.fulfillType === 2" class="f-tag voucher">电子券</span>
              <span v-else-if="g.tag === 1" class="f-tag ip">IP联名</span>
              <span v-else-if="g.tag === 3" class="f-tag hot">热卖</span>
            </div>
            <div class="g-info">
              <div class="g-name line2">{{ g.name }}</div>
              <div class="g-sub ellipsis">{{ g.subtitle || (g.fulfillType === 3 ? '凭核销码入场参赛' : g.fulfillType === 2 ? '下单即发电子核销券' : '平台自营 · 品质保障') }}</div>
              <div class="g-tags">
                <span v-if="g.beanPrice > 0" class="bean-tag">可抵 {{ g.beanPrice }} 豆≈¥{{ fmtPrice(g.beanPrice / (home.beanRate || 10)) }}</span>
                <span class="sold-tag">已售 {{ g.soldCount || 0 }}</span>
              </div>
              <div class="g-foot">
                <div class="g-price">
                  <b>¥{{ fmtPrice(g.price) }}</b>
                  <del v-if="g.originPrice && Number(g.originPrice) > Number(g.price)">¥{{ fmtPrice(g.originPrice) }}</del>
                </div>
                <button type="button" class="buy-btn" @click.stop="$router.push('/shop/goods/' + g.id)">立即购</button>
              </div>
            </div>
          </div>
        </template>
        <van-empty v-else :image-size="76" description="该分类暂无商品，敬请期待~" />

        <div class="pane-foot">
          <span @click="goAuth('/shop/cart')"><van-icon name="shopping-cart-o" /> 购物车({{ cartCount }})</span>
          <span @click="goAuth('/shop/address')"><van-icon name="location-o" /> 地址簿</span>
          <span @click="goAuth('/shop/orders')"><van-icon name="logistics" /> 商城订单</span>
        </div>
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { get } from '@/api/request'
import { getToken } from '@/utils/auth'

const router = useRouter()
const home = ref({ categories: [], recommend: [], ip: [], freight: '10', freeFreight: '199', beanRate: 10, memberBeans: 0 })
const cartCount = ref(0)
const activeKey = ref('hot')
const sort = ref('default')
const keyword = ref('')
const goods = ref([])
const loading = ref(false)

const fmtPrice = v => { const n = Number(v || 0); return Number.isInteger(n) ? n : n.toFixed(2).replace(/0$/, '') }
const goAuth = p => router.push(getToken() ? p : { path: '/login', query: { redirect: p } })

const navItems = computed(() => [
  { key: 'hot', label: '热销' },
  ...(home.value.categories || []).map(c => ({ key: 'cat:' + c.id, label: c.name, id: c.id })),
  { key: 'ip', label: 'IP联名' },
  { key: 'all', label: '全部' }
])
const activeLabel = computed(() => navItems.value.find(x => x.key === activeKey.value)?.label || '热销')

function selectNav(k) {
  activeKey.value = k
  loadGoods()
}
function setSort(s) {
  sort.value = s
  loadGoods()
}
let kwTimer = null
function onSearchInput() {
  clearTimeout(kwTimer)
  kwTimer = setTimeout(loadGoods, 320)
}

async function loadGoods() {
  loading.value = true
  try {
    const params = { pageNum: 1, pageSize: 40, sort: sort.value }
    if (keyword.value) params.keyword = keyword.value
    if (activeKey.value === 'hot') {
      if (sort.value === 'default') params.sort = 'sales'
    } else if (activeKey.value === 'ip') {
      params.tag = 1
    } else if (activeKey.value.startsWith('cat:')) {
      params.categoryId = Number(activeKey.value.slice(4))
    }
    const r = await get('/app/shop/goods', params)
    goods.value = r.data?.rows || r.data?.records || []
  } finally {
    loading.value = false
  }
}

async function init() {
  const r = await get('/app/shop/home')
  home.value = { ...home.value, ...(r.data || {}) }
  if (getToken()) {
    try { cartCount.value = (await get('/app/shop/cart/count', null, { silent: true })).data || 0 } catch { cartCount.value = 0 }
  }
  await loadGoods()
}

onMounted(init)
</script>

<style scoped>
.shop-page { height: 100vh; display: flex; flex-direction: column; background: var(--ios-bg); overflow: hidden; }
.shop-banner {
  flex-shrink: 0;
  background: linear-gradient(135deg, #c8e6ff 0%, #e6f2ff 45%, #fde8e8 100%);
  padding: calc(10px + env(safe-area-inset-top)) 14px 12px;
  border-bottom: 1px solid rgba(15, 23, 42, .06);
}
:global(html.dark) .shop-banner { background: linear-gradient(135deg, #1e293b 0%, #2a1b1f 100%); }
.bn-top { display: flex; align-items: center; gap: 8px; }
.back-btn, .ic-btn {
  width: 32px; height: 32px; border-radius: 50%; border: none;
  background: rgba(255, 255, 255, .86); color: #1e293b;
  display: inline-flex; align-items: center; justify-content: center;
  box-shadow: 0 2px 8px rgba(15, 23, 42, .08); cursor: pointer;
}
.bean-pill {
  display: inline-flex; align-items: center; gap: 5px;
  background: rgba(255, 255, 255, .95); color: #2563eb; font-size: 13px; font-weight: 600;
  padding: 5px 14px; border-radius: 999px; box-shadow: 0 3px 10px rgba(37, 99, 235, .14);
}
.bean-pill b { color: #1d4ed8; font-variant-numeric: tabular-nums; }
.bn-acts { margin-left: auto; display: flex; align-items: center; gap: 10px; }
.bn-main { display: flex; align-items: center; gap: 10px; margin: 10px 2px 9px; }
.bn-logo { width: 40px; height: 40px; border-radius: 10px; box-shadow: 0 4px 10px rgba(185, 28, 28, .22); flex-shrink: 0; }
.bn-title {
  margin: 0; font-size: 21px; font-weight: 900; letter-spacing: 1px;
  color: #1e3a8a; text-shadow: 0 1px 0 rgba(255, 255, 255, .9);
}
:global(html.dark) .bn-title { color: #f8fafc; text-shadow: none; }
.bn-sub { font-size: 11.5px; color: #475569; margin-top: 2px; }
:global(html.dark) .bn-sub { color: #cbd5e1; }
.bn-search {
  display: flex; align-items: center; gap: 6px;
  background: rgba(255, 255, 255, .94); border-radius: 999px; padding: 0 12px; height: 34px;
  box-shadow: inset 0 1px 2px rgba(15, 23, 42, .05);
}
.bn-search input { flex: 1; border: none; outline: none; background: transparent; font-size: 13px; color: #1e293b; }

.split { flex: 1; min-height: 0; display: flex; background: var(--ios-card); }
.side-nav {
  width: 90px; flex-shrink: 0; background: #f4f5f7; overflow-y: auto; scrollbar-width: none;
  padding-bottom: calc(20px + env(safe-area-inset-bottom));
}
:global(html.dark) .side-nav { background: #16161a; }
.side-nav::-webkit-scrollbar { display: none; }
.nav-it {
  padding: 14px 6px; text-align: center; font-size: 13px; color: var(--ios-text-2);
  position: relative; cursor: pointer; line-height: 1.3; border-bottom: .5px solid rgba(0, 0, 0, .03);
}
.nav-it.active { background: var(--ios-card); color: #dc2626; font-weight: 700; }
.nav-it.active::before {
  content: ''; position: absolute; left: 0; top: 50%; transform: translateY(-50%);
  width: 3.5px; height: 20px; border-radius: 0 4px 4px 0; background: #dc2626;
}

.goods-pane {
  flex: 1; min-width: 0; overflow-y: auto; padding: 10px 10px calc(24px + env(safe-area-inset-bottom));
  display: flex; flex-direction: column; gap: 10px;
}
.pane-hd { display: flex; align-items: center; justify-content: space-between; padding: 2px 2px 4px; }
.pane-title { font-size: 14px; font-weight: 700; }
.pane-sort { display: flex; gap: 10px; font-size: 11.5px; color: var(--ios-text-3); }
.pane-sort .on { color: #dc2626; font-weight: 700; }

.g-row {
  display: flex; gap: 10px; padding: 9px; border-radius: 12px;
  background: var(--ios-card); border: .5px solid var(--ios-sep);
  box-shadow: 0 2px 8px rgba(15, 23, 42, .04);
}
.g-thumb {
  width: 94px; height: 94px; border-radius: 10px; flex-shrink: 0;
  background: var(--ios-fill) center / cover no-repeat;
  position: relative; display: flex; align-items: center; justify-content: center; overflow: hidden;
}
.f-tag {
  position: absolute; left: 0; top: 0; font-size: 10px; font-weight: 700; color: #fff;
  padding: 2px 6px; border-radius: 0 0 8px 0;
}
.f-tag.ticket { background: linear-gradient(135deg, #d97706, #b45309); }
.f-tag.voucher { background: linear-gradient(135deg, #10b981, #047857); }
.f-tag.ip { background: linear-gradient(135deg, #ef4444, #b91c1c); }
.f-tag.hot { background: linear-gradient(135deg, #f97316, #ea580c); }

.g-info { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.g-name { font-size: 14.5px; font-weight: 700; line-height: 1.3; color: var(--ios-text); }
.line2 { display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.g-sub { font-size: 11.5px; color: var(--ios-text-3); margin-top: 3px; }
.g-tags { display: flex; align-items: center; gap: 6px; margin-top: 5px; flex-wrap: wrap; }
.bean-tag { font-size: 10px; font-weight: 600; color: #b45309; background: #fef3c7; padding: 1px 6px; border-radius: 4px; }
.sold-tag { font-size: 10.5px; color: var(--ios-text-3); }
.g-foot { margin-top: auto; padding-top: 6px; display: flex; align-items: center; justify-content: space-between; gap: 6px; }
.g-price b { color: #e53935; font-size: 17px; font-weight: 800; font-variant-numeric: tabular-nums; }
.g-price del { color: var(--ios-text-3); font-size: 11px; margin-left: 3px; }
.buy-btn {
  border: none; background: linear-gradient(135deg, #4fa3ff, #2563eb); color: #fff;
  font-size: 12px; font-weight: 700; padding: 5px 12px; border-radius: 999px;
  box-shadow: 0 3px 8px rgba(37, 99, 235, .24); flex-shrink: 0; cursor: pointer;
}
.pane-foot {
  margin-top: 8px; padding: 10px 4px; border-top: .5px dashed var(--ios-sep);
  display: flex; justify-content: space-around; font-size: 11.5px; color: var(--ios-text-2);
}
.pane-foot span { display: inline-flex; align-items: center; gap: 3px; cursor: pointer; }
</style>
