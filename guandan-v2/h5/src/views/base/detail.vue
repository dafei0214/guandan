<template>
  <div class="page no-tab">
    <NavBar />
    <template v-if="b">
      <van-swipe class="hero" :autoplay="4000">
        <van-swipe-item v-for="(img, i) in imgs" :key="i"><img :src="img" @click="preview(i)" /></van-swipe-item>
      </van-swipe>
      <div class="head"><h2>{{ b.name }}</h2><div class="caption">{{ b.city }} · {{ b.tableCount }} 张牌桌</div></div>
      <van-cell-group inset>
        <van-cell icon="location-o" title="地址" :label="b.address" is-link @click="openMap" />
        <van-cell icon="clock-o" title="营业时间" :value="b.businessHours" />
        <van-cell icon="phone-o" title="联系电话" :value="b.phone" is-link :url="'tel:' + b.phone" />
        <van-cell v-if="b.orgId" icon="cluster-o" title="所属组织" value="进入主页" is-link :to="'/org/' + b.orgId" />
      </van-cell-group>
      <template v-if="items.length">
        <div class="section-title">到店套餐 · 周边商家 <span class="more" @click="$router.push('/mine/merchant-orders')">我的核销码</span></div>
        <div class="card">
          <div v-for="it in items" :key="it.id" class="pkg" @click="$router.push('/goods/' + it.id)">
            <img :src="it.cover || b.cover" class="pimg" />
            <div class="pmain">
              <div class="pt ellipsis">{{ it.name }}</div>
              <div class="caption ellipsis">{{ it.merchantName }} · {{ it.description || '到店出示核销码即可使用' }}</div>
              <div class="pmeta">
                <b class="sp">¥{{ Number(it.price || 0).toFixed(2) }}</b>
                <s v-if="Number(it.originPrice) > Number(it.price)" class="op">¥{{ Number(it.originPrice).toFixed(0) }}</s>
                <span class="footnote">已售 {{ it.soldCount || 0 }} · 剩 {{ it.stock }}</span>
              </div>
            </div>
            <van-button size="small" round type="primary" :disabled="it.stock <= 0" @click.stop="$router.push('/goods/' + it.id)">{{ it.stock > 0 ? '抢购' : '售罄' }}</van-button>
          </div>
        </div>
      </template>
      <div class="section-title">基地介绍</div>
      <div class="card card-pad text">{{ b.intro || '暂无介绍' }}</div>
      <div class="section-title">会员权益</div>
      <div class="card card-pad caption">开通本基地会员卡后，到店出示核销码即可抵扣免费次数，享受积分赛事优先报名。</div>
      <div style="height:80px" />
      <div class="bottom-bar">
        <van-button round plain type="primary" size="small" @click="$router.push({ path: '/match/create', query: { baseId: b.id } })">约局</van-button>
        <van-button round plain type="warning" size="small" @click="$router.push('/base/' + b.id + '/session')">开台点茶</van-button>
        <van-button round plain type="primary" size="small" @click="$router.push({ path: '/mine/member', query: { baseId: b.id } })">月/年卡</van-button>
        <van-button round block type="primary" size="small" icon="calendar-o" @click="$router.push('/base/' + b.id + '/book')">预约牌桌</van-button>
      </div>
    </template>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { showImagePreview } from 'vant'
import { get } from '@/api/request'
import NavBar from '@/components/NavBar.vue'
const route = useRoute()
const b = ref(null), items = ref([])
const imgs = computed(() => {
  const raw = b.value?.images
  let arr = []
  if (raw) {
    try { const j = JSON.parse(raw); arr = Array.isArray(j) ? j : raw.split(',') } catch { arr = raw.split(',') }
  }
  return [...new Set([b.value?.cover, ...arr].filter(Boolean))]
})
const preview = i => showImagePreview({ images: imgs.value, startPosition: i })
function openMap() {
  const { latitude: lat, longitude: lng, name, address } = b.value
  if (lat && lng) location.href = `https://uri.amap.com/marker?position=${lng},${lat}&name=${encodeURIComponent(name)}&src=guandan&coordinate=gaode`
  else location.href = `https://uri.amap.com/search?keyword=${encodeURIComponent(address)}`
}
async function loadItems() {
  const groups = (await get('/app/mall', { baseId: route.params.id }, { silent: true })).data || []
  items.value = groups.flatMap(x => x.goods.map(g => ({ ...g, merchantName: x.merchant.name })))
}
onMounted(async () => {
  b.value = (await get('/app/bases/' + route.params.id)).data
  loadItems()
})
</script>
<style scoped>
.hero { aspect-ratio: 16 / 9; } .hero img { width: 100%; height: 100%; object-fit: cover; display: block; }
.head { padding: 14px 20px 12px; } .head h2 { margin: 0 0 4px; font-size: 24px; }
.text { line-height: 1.65; white-space: pre-wrap; }
.bottom-bar .van-button:not(.van-button--block) { flex-shrink: 0; }
.pkg { display: flex; align-items: center; gap: 10px; padding: 12px 14px; position: relative; }
.pkg + .pkg::before { content: ''; position: absolute; top: 0; left: 82px; right: 0; border-top: .5px solid var(--ios-sep); }
.pimg { width: 58px; height: 58px; border-radius: 10px; object-fit: cover; flex-shrink: 0; }
.pmain { flex: 1; min-width: 0; } .pt { font-weight: 600; margin-bottom: 2px; }
.pmeta { display: flex; align-items: baseline; gap: 6px; margin-top: 3px; }
.sp { color: var(--ios-red); font-size: 16px; font-variant-numeric: tabular-nums; }
.op { font-size: 12px; color: var(--ios-text-3); }
</style>
