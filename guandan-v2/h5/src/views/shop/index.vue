<template>
  <div class="page no-tab">
    <NavBar title="供应商城">
      <template #right>
        <div class="nav-icons">
          <van-badge :content="cartCount || ''" max="99">
            <van-icon name="shopping-cart-o" size="21" color="var(--ios-text)" @click="goAuth('/shop/cart')" />
          </van-badge>
          <van-icon name="orders-o" size="21" color="var(--ios-text)" @click="goAuth('/shop/orders')" />
        </div>
      </template>
    </NavBar>

    <div class="search-bar" @click="$router.push('/shop/list')">
      <van-icon name="search" color="var(--ios-text-3)" size="16" />
      <span>搜索掼蛋牌具、桌布、山城IP周边...</span>
    </div>

    <van-pull-refresh v-model="refreshing" @refresh="load">
      <div class="hero-card" @click="$router.push('/shop/list?tag=1')">
        <div class="hero-tag">平台自营 · 正品直发</div>
        <div class="hero-title">山城约掼 IP 联名馆</div>
        <div class="hero-sub">专业赛事牌具 · 静音桌布 · 发牌器 · 文创周边</div>
        <div class="hero-foot">
          <span>满 ¥{{ home.freeFreight }} 包邮（基础运费 ¥{{ home.freight }}）</span>
          <span class="hero-btn">逛一逛 <van-icon name="arrow" /></span>
        </div>
      </div>

      <div v-if="home.categories.length" class="card cats">
        <div v-for="(c, i) in home.categories" :key="c.id" class="cat" @click="$router.push('/shop/list?categoryId=' + c.id)">
          <div class="cat-ic" :style="{ background: CAT_BG[i % CAT_BG.length] }">
            <img v-if="c.icon && (c.icon.startsWith('/') || c.icon.startsWith('http'))" :src="c.icon" />
            <van-icon v-else :name="catIcon(c.name, i)" />
          </div>
          <span class="ellipsis">{{ c.name }}</span>
        </div>
        <div class="cat" @click="$router.push('/shop/list')">
          <div class="cat-ic" style="background:linear-gradient(135deg,#8e8e93,#636366)"><van-icon name="apps-o" /></div>
          <span>全部商品</span>
        </div>
      </div>

      <template v-if="home.ip.length">
        <div class="section-title">
          山城约掼 IP 款
          <span class="more" @click="$router.push('/shop/list?tag=1')">全部</span>
        </div>
        <div class="hscroll">
          <div v-for="g in home.ip" :key="g.id" class="ip-card" @click="$router.push('/shop/goods/' + g.id)">
            <div class="ip-img" :style="g.cover ? { backgroundImage: `url(${g.cover})` } : null">
              <van-icon v-if="!g.cover" name="gift-o" size="32" color="var(--ios-red)" />
              <span class="badge-tag ip">IP联名</span>
            </div>
            <div class="ip-body">
              <div class="gn ellipsis">{{ g.name }}</div>
              <div class="gp"><b>¥{{ fmtPrice(g.price) }}</b><del v-if="g.originPrice && Number(g.originPrice) > Number(g.price)">¥{{ fmtPrice(g.originPrice) }}</del></div>
            </div>
          </div>
        </div>
      </template>

      <div class="section-title">
        精选推荐
        <span class="more" @click="$router.push('/shop/list')">更多</span>
      </div>
      <div class="grid">
        <div v-for="g in home.recommend" :key="g.id" class="gcard" @click="$router.push('/shop/goods/' + g.id)">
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

      <van-empty v-if="loaded && !home.recommend.length && !home.ip.length" description="商城商品筹备中" />

      <div class="card card-pad footer-strip">
        <div class="fs-item" @click="goAuth('/shop/cart')"><van-icon name="shopping-cart-o" color="var(--ios-red)" /> 购物车<span v-if="cartCount">({{ cartCount }})</span></div>
        <div class="fs-item" @click="goAuth('/shop/orders')"><van-icon name="logistics" color="#007aff" /> 商城订单</div>
        <div class="fs-item" @click="goAuth('/shop/address')"><van-icon name="location-o" color="#34c759" /> 收货地址</div>
      </div>
      <div style="height:24px" />
    </van-pull-refresh>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { get } from '@/api/request'
import { getToken } from '@/utils/auth'
import NavBar from '@/components/NavBar.vue'

const router = useRouter()
const home = ref({ categories: [], recommend: [], ip: [], freight: '10', freeFreight: '199' })
const cartCount = ref(0), refreshing = ref(false), loaded = ref(false)
const TAG_MAP = { 1: ['IP联名', 'ip'], 2: ['新品', 'new'], 3: ['热卖', 'hot'] }
const CAT_BG = [
  'linear-gradient(135deg,#ff6b5e,#ff3b30)',
  'linear-gradient(135deg,#34c759,#248a3d)',
  'linear-gradient(135deg,#5ac8fa,#007aff)',
  'linear-gradient(135deg,#ffb340,#ff9500)',
  'linear-gradient(135deg,#af52de,#5856d6)',
  'linear-gradient(135deg,#ff6b8a,#ff2d55)'
]
const ICONS = ['gem-o', 'gift-o', 'bag-o', 'award-o', 'hot-o', 'star-o']
function catIcon(name = '', i = 0) {
  if (name.includes('牌')) return 'diamond-o'
  if (name.includes('布') || name.includes('垫') || name.includes('桌')) return 'stop-circle-o'
  if (name.includes('器') || name.includes('机') || name.includes('筹')) return 'setting-o'
  if (name.includes('衣') || name.includes('帽') || name.includes('服')) return 'bag-o'
  if (name.includes('IP') || name.includes('文创') || name.includes('礼')) return 'gift-o'
  return ICONS[i % ICONS.length]
}
const fmtPrice = v => { const n = Number(v || 0); return Number.isInteger(n) ? n : n.toFixed(2).replace(/0$/, '') }
const goAuth = p => router.push(getToken() ? p : { path: '/login', query: { redirect: p } })

async function load() {
  try {
    const r = await get('/app/shop/home')
    home.value = r.data || home.value
    if (getToken()) {
      try { cartCount.value = (await get('/app/shop/cart/count', null, { silent: true })).data || 0 } catch { cartCount.value = 0 }
    }
  } finally { refreshing.value = false; loaded.value = true }
}
onMounted(load)
</script>
<style scoped>
.nav-icons { display: flex; align-items: center; gap: 16px; }
.search-bar { margin: 10px 16px 8px; height: 38px; border-radius: 12px; background: var(--ios-fill); display: flex; align-items: center; gap: 8px; padding: 0 14px; font-size: 14px; color: var(--ios-text-3); }
.hero-card { margin: 6px 16px 12px; border-radius: 18px; padding: 20px 18px 16px; color: #fff; background: linear-gradient(135deg, #c8102e 0%, #ff453a 55%, #ff9500 100%); box-shadow: 0 10px 26px rgba(200,16,46,.22); position: relative; overflow: hidden; }
.hero-card::after { content: '♠ ♥'; position: absolute; right: 16px; top: 8px; font-size: 54px; opacity: .12; letter-spacing: 6px; pointer-events: none; }
.hero-tag { display: inline-block; font-size: 11px; font-weight: 600; padding: 3px 9px; border-radius: 99px; background: rgba(255,255,255,.22); backdrop-filter: blur(6px); margin-bottom: 8px; }
.hero-title { font-size: 22px; font-weight: 800; letter-spacing: .3px; }
.hero-sub { font-size: 13px; opacity: .9; margin-top: 4px; }
.hero-foot { display: flex; align-items: center; justify-content: space-between; margin-top: 14px; padding-top: 10px; border-top: .5px solid rgba(255,255,255,.25); font-size: 12px; }
.hero-btn { background: #fff; color: #c8102e; font-weight: 700; padding: 4px 12px; border-radius: 99px; display: inline-flex; align-items: center; gap: 2px; }
.cats { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px 4px; padding: 14px 8px; }
.cat { display: flex; flex-direction: column; align-items: center; gap: 6px; font-size: 12px; min-width: 0; }
.cat span { max-width: 100%; padding: 0 4px; }
.cat-ic { width: 44px; height: 44px; border-radius: 13px; color: #fff; font-size: 22px; display: flex; align-items: center; justify-content: center; overflow: hidden; }
.cat-ic img { width: 100%; height: 100%; object-fit: cover; }
.hscroll { display: flex; gap: 10px; overflow-x: auto; padding: 0 16px 4px; scrollbar-width: none; }
.hscroll::-webkit-scrollbar { display: none; }
.ip-card { flex: 0 0 140px; background: var(--ios-card); border-radius: 14px; overflow: hidden; box-shadow: 0 2px 10px rgba(0,0,0,.04); }
.ip-img { width: 100%; aspect-ratio: 1 / 1; background: var(--ios-fill) center / cover no-repeat; position: relative; display: flex; align-items: center; justify-content: center; }
.ip-body { padding: 8px 10px 10px; }
.grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; padding: 0 16px; }
.gcard { background: var(--ios-card); border-radius: 14px; overflow: hidden; box-shadow: 0 2px 10px rgba(0,0,0,.04); display: flex; flex-direction: column; }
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
.footer-strip { display: grid; grid-template-columns: repeat(3, 1fr); margin-top: 16px; text-align: center; font-size: 13px; font-weight: 600; }
.fs-item { display: flex; align-items: center; justify-content: center; gap: 5px; padding: 4px 0; }
.fs-item + .fs-item { border-left: .5px solid var(--ios-sep); }
</style>
