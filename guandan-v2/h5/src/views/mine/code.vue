<template>
  <div class="page no-tab">
    <NavBar />
    <div class="card box">
      <div class="caption">到店出示给基地工作人员扫码核销</div>
      <div class="qr"><img v-if="qr" :src="qr" :class="{ exp: left <= 0 }" /><div v-if="left <= 0" class="mask" @click="gen">已过期<br />点击刷新</div></div>
      <div class="code">{{ code.replace(/(\d{3})(\d{3})/, '$1 $2') }}</div>
      <div class="footnote">{{ left > 0 ? `${mm}:${ss} 后自动刷新` : '核销码已过期' }} · <span class="link" @click="gen">刷新</span></div>
    </div>
    <div class="section-title">可用权益</div>
    <van-cell-group inset>
      <van-cell v-for="b in bases" :key="b.baseId" :title="b.baseName" :value="b.remainTimes >= 9000 ? '不限次（自带茶）' : ('剩余 ' + b.remainTimes + ' 次')" icon="vip-card-o" />
      <van-cell icon="coupon-o" title="免费畅玩券" :value="user.couponCount + ' 张'" is-link to="/mine/coupons" />
    </van-cell-group>
    <p class="footnote" style="margin:12px 32px">核销码 5 分钟内有效，仅限本人使用。基地老板核销后，剩余次数实时扣减并通知您。</p>
  </div>
</template>
<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import QRCode from 'qrcode'
import { get, post } from '@/api/request'
import { useUserStore } from '@/store/user'
import NavBar from '@/components/NavBar.vue'
const user = useUserStore()
const code = ref(''), qr = ref(''), left = ref(0), bases = ref([])
const mm = computed(() => String(Math.floor(left.value / 60)).padStart(2, '0')), ss = computed(() => String(left.value % 60).padStart(2, '0'))
let timer
async function gen() {
  const r = (await post('/app/mine/verifyCode')).data
  code.value = r.code; left.value = r.expireSeconds
  qr.value = await QRCode.toDataURL(r.content, { margin: 1, width: 480 })
}
onMounted(async () => {
  gen(); user.load()
  bases.value = (await get('/app/mine/cards')).data.bases
  timer = setInterval(() => { if (left.value > 0 && --left.value === 0) gen() }, 1000)
})
onUnmounted(() => clearInterval(timer))
</script>
<style scoped>
.box { margin-top: 16px; padding: 22px 16px; text-align: center; }
.qr { position: relative; width: 220px; height: 220px; margin: 16px auto 10px; background: #fff; border-radius: 12px; padding: 10px; }
.qr img { width: 100%; height: 100%; display: block; } .qr img.exp { opacity: .1; }
.mask { position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; color: #1c1c1e; font-weight: 600; }
.code { font-size: 30px; font-weight: 700; letter-spacing: 4px; font-variant-numeric: tabular-nums; margin-bottom: 4px; }
.link { color: var(--ios-red); }
</style>
