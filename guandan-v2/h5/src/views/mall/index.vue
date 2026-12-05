<template>
  <div class="page no-tab">
    <NavBar><template #right><span v-if="logged" class="nav-act" @click="$router.push('/mine/merchant-orders')">我的订单</span></template></NavBar>
    <van-pull-refresh v-model="refreshing" @refresh="load">
      <div class="segment" style="margin-top:12px">
        <div :class="{ on: cat === null }" @click="cat = null">全部</div>
        <div v-for="c in dict.gd_merchant_category || []" :key="c.value" :class="{ on: cat === c.value }" @click="cat = c.value">{{ c.text }}</div>
      </div>
      <div v-for="s in shown" :key="s.merchant.id" class="card shop">
        <div class="sh">
          <span class="logo">{{ s.merchant.name.slice(0, 1) }}</span>
          <div class="main"><b>{{ s.merchant.name }}</b><div class="footnote ellipsis">{{ dictLabel(dict, 'gd_merchant_category', s.merchant.category) }} · {{ s.merchant.address }}</div></div>
        </div>
        <div class="goods">
          <div v-for="g in s.goods" :key="g.id" class="g" @click="$router.push('/goods/' + g.id)">
            <div class="gc" :style="g.cover ? { backgroundImage: `url(${g.cover})` } : null"><van-icon v-if="!g.cover" name="gift-o" /></div>
            <div class="gn ellipsis">{{ g.name }}</div>
            <div class="gp"><b>¥{{ Number(g.price) }}</b><del v-if="g.originPrice">¥{{ Number(g.originPrice) }}</del></div>
            <div class="footnote">已售 {{ g.soldCount || 0 }}</div>
          </div>
        </div>
      </div>
      <van-empty v-if="loaded && !shown.length" description="暂无在售商品" />
      <div class="join card card-pad" @click="$router.push('/mine/merchant')">
        <van-icon name="shop-o" size="22" color="#ff3b30" />
        <div class="main"><b>商家入驻</b><div class="footnote">茶饮、牌具、餐饮商家可入驻，到店核销，按月结算</div></div>
        <van-icon name="arrow" color="var(--ios-text-3)" />
      </div>
    </van-pull-refresh>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { get } from '@/api/request'
import { useDict, dictLabel } from '@/utils'
import { getToken } from '@/utils/auth'
import NavBar from '@/components/NavBar.vue'
const dict = useDict('gd_merchant_category')
const list = ref([]), refreshing = ref(false), loaded = ref(false), cat = ref(null), logged = !!getToken()
const shown = computed(() => list.value.filter(s => cat.value === null || s.merchant.category === cat.value))
async function load() { try { list.value = (await get('/app/mall')).data } finally { refreshing.value = false; loaded.value = true } }
onMounted(load)
</script>
<style scoped>
.nav-act { color: var(--ios-red); font-size: 15px; }
.segment { overflow-x: auto; } .segment > div { white-space: nowrap; padding: 0 10px; }
.sh { display: flex; gap: 10px; align-items: center; padding: 12px 14px 8px; }
.logo { width: 38px; height: 38px; border-radius: 10px; background: linear-gradient(135deg, #ff9500, #ff3b30); color: #fff; font-weight: 700; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.main { flex: 1; min-width: 0; }
.goods { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; padding: 4px 14px 14px; }
.gc { aspect-ratio: 4 / 3; border-radius: 10px; background: var(--ios-bg) center / cover; display: flex; align-items: center; justify-content: center; font-size: 30px; color: var(--ios-orange); }
.gn { font-size: 14px; font-weight: 600; margin-top: 6px; }
.gp b { color: var(--ios-red); font-size: 17px; } .gp del { color: var(--ios-text-3); font-size: 12px; margin-left: 4px; }
.join { display: flex; align-items: center; gap: 12px; }
</style>
