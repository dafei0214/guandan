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
      </van-cell-group>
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
import { useRoute } from 'vue-router'
import { showImagePreview } from 'vant'
import { get } from '@/api/request'
import NavBar from '@/components/NavBar.vue'
const route = useRoute()
const b = ref(null)
const imgs = computed(() => [b.value.cover, ...(b.value.images ? b.value.images.split(',') : [])].filter(Boolean))
const preview = i => showImagePreview({ images: imgs.value, startPosition: i })
function openMap() {
  const { latitude: lat, longitude: lng, name, address } = b.value
  if (lat && lng) location.href = `https://uri.amap.com/marker?position=${lng},${lat}&name=${encodeURIComponent(name)}&src=guandan&coordinate=gaode`
  else location.href = `https://uri.amap.com/search?keyword=${encodeURIComponent(address)}`
}
onMounted(async () => { b.value = (await get('/app/bases/' + route.params.id)).data })
</script>
<style scoped>
.hero { aspect-ratio: 16 / 9; } .hero img { width: 100%; height: 100%; object-fit: cover; display: block; }
.head { padding: 14px 20px 12px; } .head h2 { margin: 0 0 4px; font-size: 24px; }
.text { line-height: 1.65; white-space: pre-wrap; }
.bottom-bar .van-button:not(.van-button--block) { flex-shrink: 0; }
</style>
