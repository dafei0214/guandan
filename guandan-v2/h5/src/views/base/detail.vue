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
        <div class="section-title">到店引流套餐 <span class="more" @click="$router.push('/mine/merchant-orders')">我的核销码</span></div>
        <div class="card">
          <div v-for="it in items" :key="it.id" class="pkg">
            <img :src="it.cover || b.cover" class="pimg" />
            <div class="pmain">
              <div class="pt ellipsis">{{ it.name }}</div>
              <div class="caption ellipsis">{{ it.intro || '到店出示核销码即可使用' }}</div>
              <div class="pmeta">
                <b class="sp">¥{{ Number(it.salePrice || 0).toFixed(2) }}</b>
                <s v-if="Number(it.originPrice) > Number(it.salePrice)" class="op">¥{{ Number(it.originPrice).toFixed(0) }}</s>
                <span class="footnote">已售 {{ it.soldCount || 0 }} · 剩 {{ it.stock }}</span>
              </div>
            </div>
            <van-button size="small" round type="primary" :disabled="it.stock <= 0" :loading="buying === it.id" @click="buy(it)">{{ it.stock > 0 ? '抢购' : '售罄' }}</van-button>
          </div>
        </div>
      </template>
      <div class="section-title">基地介绍</div>
      <div class="card card-pad text">{{ b.intro || '暂无介绍' }}</div>
      <div class="section-title">会员权益</div>
      <div class="card card-pad caption">开通本基地会员卡后，到店出示核销码即可抵扣免费次数，享受积分赛事优先报名。</div>
      <div style="height:80px" />
      <div class="bottom-bar">
        <van-button round plain type="primary" icon="friends-o" @click="$router.push({ path: '/match/create', query: { baseId: b.id } })">在此约局</van-button>
        <van-button round plain type="primary" icon="vip-card-o" @click="$router.push({ path: '/mine/member', query: { baseId: b.id } })">开卡</van-button>
        <van-button round block type="primary" icon="calendar-o" @click="$router.push('/base/' + b.id + '/book')">预约牌桌</van-button>
      </div>
    </template>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showImagePreview, showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import NavBar from '@/components/NavBar.vue'
const route = useRoute(), router = useRouter()
const b = ref(null), items = ref([]), buying = ref(null)
const imgs = computed(() => [b.value.cover, ...(b.value.images ? b.value.images.split(',') : [])].filter(Boolean))
const preview = i => showImagePreview({ images: imgs.value, startPosition: i })
function openMap() {
  const { latitude: lat, longitude: lng, name, address } = b.value
  if (lat && lng) location.href = `https://uri.amap.com/marker?position=${lng},${lat}&name=${encodeURIComponent(name)}&src=guandan&coordinate=gaode`
  else location.href = `https://uri.amap.com/search?keyword=${encodeURIComponent(address)}`
}
async function loadItems() {
  items.value = (await get('/app/v25/merchant/items', { baseId: route.params.id }, { silent: true })).data || []
}
async function buy(it) {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  await showConfirmDialog({ title: '确认模拟下单', message: `购买「${it.name}」×1，实付 ¥${Number(it.salePrice).toFixed(2)}（合规模拟支付），立即生成到店核销码。` })
  buying.value = it.id
  try {
    const r = await post('/app/v25/merchant/orders', { itemId: it.id, quantity: 1 })
    showSuccessToast(`下单成功，核销码 ${r.data.verifyCode}`)
    router.push('/mine/merchant-orders')
  } finally { buying.value = null }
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
