<template>
  <div class="page no-tab">
    <NavBar title="全部商品">
      <template #right>
        <van-icon name="shopping-cart-o" size="21" color="var(--ios-text)" @click="$router.push('/shop/cart')" />
      </template>
    </NavBar>

    <div class="sticky-top">
      <van-search v-model="keyword" shape="round" placeholder="搜索商品名称、卖点" show-action @search="reset" @clear="reset">
        <template #action><span class="search-btn" @click="reset">搜索</span></template>
      </van-search>

      <div class="chips-bar">
        <span class="pill" :class="{ on: categoryId === null && tag === null }" @click="pickCat(null)">全部</span>
        <span class="pill" :class="{ on: tag === 1 }" @click="pickTag(1)">山城IP</span>
        <span class="pill" :class="{ on: tag === 3 }" @click="pickTag(3)">热卖</span>
        <span class="pill" :class="{ on: tag === 2 }" @click="pickTag(2)">新品</span>
        <span v-for="c in categories" :key="c.id" class="pill" :class="{ on: categoryId === c.id }" @click="pickCat(c.id)">{{ c.name }}</span>
      </div>

      <div class="sort-bar">
        <div :class="{ on: sort === 'default' }" @click="setSort('default')">综合</div>
        <div :class="{ on: sort === 'sales' }" @click="setSort('sales')">销量</div>
        <div :class="{ on: sort === 'priceAsc' || sort === 'priceDesc' }" @click="togglePrice">
          价格 <span class="arr">{{ sort === 'priceAsc' ? '↑' : sort === 'priceDesc' ? '↓' : '↕' }}</span>
        </div>
      </div>
    </div>

    <van-pull-refresh v-model="state.refreshing" @refresh="onRefresh">
      <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="没有更多商品了" @load="onLoad">
        <div class="grid">
          <div v-for="g in list" :key="g.id" class="gcard" @click="$router.push('/shop/goods/' + g.id)">
            <div class="gimg" :style="g.cover ? { backgroundImage: `url(${g.cover})` } : null">
              <van-icon v-if="!g.cover" name="bag-o" size="36" color="var(--ios-text-3)" />
              <span v-if="TAG_MAP[g.tag]" class="badge-tag" :class="TAG_MAP[g.tag][1]">{{ TAG_MAP[g.tag][0] }}</span>
            </div>
            <div class="gbody">
              <div class="gn line2">{{ g.name }}</div>
              <div v-if="g.subtitle" class="footnote ellipsis">{{ g.subtitle }}</div>
              <div class="gfoot">
                <div class="gp"><b>¥{{ fmtPrice(g.price) }}</b><del v-if="g.originPrice && Number(g.originPrice) > Number(g.price)">¥{{ fmtPrice(g.originPrice) }}</del></div>
                <span class="footnote">已售 {{ g.soldCount || 0 }}</span>
              </div>
            </div>
          </div>
        </div>
        <van-empty v-if="state.finished && !list.length" description="没有找到符合条件的商品" />
      </van-list>
    </van-pull-refresh>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { get } from '@/api/request'
import { useList } from '@/utils/useList'
import NavBar from '@/components/NavBar.vue'

const route = useRoute()
const TAG_MAP = { 1: ['IP联名', 'ip'], 2: ['新品', 'new'], 3: ['热卖', 'hot'] }
const categories = ref([])
const categoryId = ref(route.query.categoryId ? Number(route.query.categoryId) : null)
const tag = ref(route.query.tag ? Number(route.query.tag) : null)
const keyword = ref(route.query.keyword || '')
const sort = ref(route.query.sort || 'default')

const { list, state, onLoad, onRefresh, reset } = useList('/app/shop/goods', () => ({
  categoryId: categoryId.value || undefined,
  tag: tag.value || undefined,
  keyword: keyword.value.trim() || undefined,
  sort: sort.value
}), 10)

const fmtPrice = v => { const n = Number(v || 0); return Number.isInteger(n) ? n : n.toFixed(2).replace(/0$/, '') }
function pickCat(id) { categoryId.value = id; tag.value = null; reset() }
function pickTag(t) { tag.value = tag.value === t ? null : t; categoryId.value = null; reset() }
function setSort(s) { if (sort.value !== s) { sort.value = s; reset() } }
function togglePrice() { sort.value = sort.value === 'priceAsc' ? 'priceDesc' : 'priceAsc'; reset() }

onMounted(async () => {
  try { categories.value = (await get('/app/shop/home', null, { silent: true })).data?.categories || [] } catch { /* ignore */ }
})
</script>
<style scoped>
.sticky-top { position: sticky; top: 46px; z-index: 9; background: var(--ios-bg); padding-bottom: 6px; }
:deep(.van-search) { background: var(--ios-bg); padding: 8px 12px 6px; }
:deep(.van-search__content) { background: var(--ios-card); }
.search-btn { color: var(--ios-red); font-weight: 600; font-size: 14px; }
.chips-bar { display: flex; gap: 8px; overflow-x: auto; padding: 4px 16px 8px; scrollbar-width: none; }
.chips-bar::-webkit-scrollbar { display: none; }
.pill { flex-shrink: 0; padding: 5px 12px; border-radius: 99px; font-size: 12px; background: var(--ios-card); color: var(--ios-text-2); border: .5px solid var(--ios-sep); }
.pill.on { background: var(--ios-red); color: #fff; border-color: var(--ios-red); font-weight: 600; }
.sort-bar { display: grid; grid-template-columns: repeat(3, 1fr); text-align: center; font-size: 13px; color: var(--ios-text-2); background: var(--ios-card); margin: 0 16px; border-radius: 10px; height: 34px; align-items: center; }
.sort-bar .on { color: var(--ios-red); font-weight: 700; }
.arr { font-size: 11px; }
.grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; padding: 10px 16px 6px; }
.gcard { background: var(--ios-card); border-radius: 14px; overflow: hidden; display: flex; flex-direction: column; }
.gimg { width: 100%; aspect-ratio: 1 / 1; background: var(--ios-fill) center / cover no-repeat; position: relative; display: flex; align-items: center; justify-content: center; }
.badge-tag { position: absolute; left: 8px; top: 8px; font-size: 10px; font-weight: 700; color: #fff; padding: 2px 7px; border-radius: 6px; }
.badge-tag.ip { background: linear-gradient(135deg,#ff3b30,#c8102e); }
.badge-tag.new { background: linear-gradient(135deg,#34c759,#248a3d); }
.badge-tag.hot { background: linear-gradient(135deg,#ff9500,#ff5e3a); }
.gbody { padding: 10px; flex: 1; display: flex; flex-direction: column; gap: 4px; }
.gn { font-size: 14px; font-weight: 600; line-height: 1.35; }
.line2 { display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.gfoot { margin-top: auto; padding-top: 4px; display: flex; align-items: baseline; justify-content: space-between; gap: 4px; }
.gp b { color: var(--ios-red); font-size: 16px; font-variant-numeric: tabular-nums; }
.gp del { color: var(--ios-text-3); font-size: 11px; margin-left: 3px; font-variant-numeric: tabular-nums; }
</style>
