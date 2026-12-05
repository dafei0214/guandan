<template>
  <div class="page no-tab">
    <NavBar><template #right><span class="nav-act" @click="$router.push('/mine/orders')">开卡记录</span></template></NavBar>
    <van-pull-refresh v-model="refreshing" @refresh="load">
      <div v-for="r in reminders" :key="r.cardId" class="renew" @click="renew(r)">
        <van-icon name="warning" />
        <div class="rm"><b>{{ r.cardName }} · {{ r.baseName }}</b><div>{{ r.reason }}，续费后继续免费畅玩</div></div>
        <span class="rb">去续费</span>
      </div>
      <div class="section-title">各基地剩余免费次数</div>
      <div v-if="bases.length" class="hs">
        <div v-for="b in bases" :key="b.baseId" class="rem" @click="$router.push('/base/' + b.baseId)">
          <div class="caption ellipsis">{{ b.baseName }}</div>
          <div class="n">{{ b.remainTimes }}<small> 次</small></div>
          <div class="footnote">{{ b.cardCount }} 张卡 · {{ fmt(b.nearestExpire, 'YYYY-MM-DD') }} 起到期</div>
        </div>
      </div>
      <div v-else class="card card-pad caption">暂无可用会员卡，开通后可在对应基地免费畅玩。</div>
      <div class="section-title">开通会员卡</div>
      <div v-for="t in types" :key="t.id" class="vcard" :class="{ on: form.cardTypeId === t.id }" :style="{ background: t.color || '#2c2c2e' }" @click="form.cardTypeId = t.id">
        <div class="vrow"><span class="vn">{{ t.name }}</span><van-icon v-if="form.cardTypeId === t.id" name="checked" size="22" /></div>
        <div class="vp"><small>¥</small>{{ Number(t.price) }}</div>
        <div class="vd">{{ t.freeTimes }} 次免费畅玩 · 有效期 {{ t.validDays }} 天</div>
        <div class="vd2">{{ t.description }}</div>
      </div>
      <van-cell-group inset style="margin-top:4px">
        <van-cell title="适用基地" :value="baseName || '请选择'" is-link @click="showBase = true" />
      </van-cell-group>
      <p class="footnote" style="margin:8px 32px 0">会员卡按基地开通，次数仅在所选基地核销使用。当前为演示环境，支付为模拟支付。</p>
      <div style="height:90px" />
    </van-pull-refresh>
    <div class="bottom-bar">
      <div class="sum"><span class="caption">合计</span> <b>¥{{ cur ? Number(cur.price) : 0 }}</b></div>
      <van-button round type="primary" style="flex:1" :loading="paying" :disabled="!form.cardTypeId || !form.baseId" @click="buy">立即开通</van-button>
    </div>
    <van-popup v-model:show="showBase" round position="bottom">
      <van-picker title="选择基地" :columns="baseCols" @confirm="onBase" @cancel="showBase = false" />
    </van-popup>
    <van-popup v-model:show="showPay" round position="bottom" :close-on-click-overlay="false" closeable @close="showPay = false">
      <div v-if="order" class="pay">
        <div class="caption">微信支付（模拟）</div>
        <div class="pp">¥{{ Number(order.amount) }}</div>
        <div class="footnote">{{ order.cardName }} · {{ baseName }}</div>
        <div class="footnote">订单号 {{ order.orderNo }}</div>
        <van-button round block type="success" :loading="paying" style="margin-top:20px" @click="pay">确认支付</van-button>
      </div>
    </van-popup>
  </div>
</template>
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { showDialog } from 'vant'
import { get, post } from '@/api/request'
import { fmt } from '@/utils'
import { useUserStore } from '@/store/user'
import NavBar from '@/components/NavBar.vue'
const route = useRoute(), user = useUserStore()
const reminders = ref([]), bases = ref([]), types = ref([]), allBases = ref([]), refreshing = ref(false)
const showBase = ref(false), showPay = ref(false), paying = ref(false), order = ref(null)
const form = reactive({ cardTypeId: null, baseId: route.query.baseId ? Number(route.query.baseId) : null })
const cur = computed(() => types.value.find(t => t.id === form.cardTypeId))
const baseCols = computed(() => allBases.value.map(b => ({ text: b.name, value: b.id })))
const baseName = computed(() => allBases.value.find(b => b.id === form.baseId)?.name || '')
const onBase = ({ selectedValues }) => { form.baseId = selectedValues[0]; showBase.value = false }
async function load() {
  const [c, t, b] = await Promise.all([get('/app/mine/cards'), get('/app/mine/cardTypes'), get('/app/bases', { pageSize: 50 })])
  bases.value = c.data.bases; reminders.value = c.data.reminders || []; types.value = t.data; allBases.value = b.data.records
  if (!form.cardTypeId && types.value.length) form.cardTypeId = types.value[0].id
  refreshing.value = false
}
function renew(r) {
  form.cardTypeId = r.cardTypeId; form.baseId = r.baseId
  document.querySelector('.vcard.on')?.scrollIntoView({ behavior: 'smooth', block: 'center' })
}
async function buy() {
  paying.value = true
  try { order.value = (await post('/app/mine/orders', form)).data; showPay.value = true } finally { paying.value = false }
}
async function pay() {
  paying.value = true
  try {
    const r = await post(`/app/mine/orders/${order.value.orderNo}/pay`)
    showPay.value = false
    await showDialog({ title: '开通成功', message: `${r.data.cardName}\n卡号 ${r.data.cardNo}\n${r.data.totalTimes} 次 · ${fmt(r.data.expireTime, 'YYYY-MM-DD')} 到期` })
    load(); user.load()
  } finally { paying.value = false }
}
onMounted(load)
</script>
<style scoped>
.nav-act { color: var(--ios-red); font-size: 15px; }
.renew { margin: 12px 16px 0; padding: 12px 14px; border-radius: 14px; display: flex; align-items: center; gap: 10px; background: rgba(255, 149, 0, .12); color: var(--ios-orange); }
.renew > .van-icon { font-size: 22px; flex-shrink: 0; }
.rm { flex: 1; min-width: 0; font-size: 12px; } .rm b { font-size: 14px; display: block; color: var(--ios-text); }
.rb { flex-shrink: 0; white-space: nowrap; padding: 5px 12px; border-radius: 14px; background: var(--ios-orange); color: #fff; font-size: 13px; font-weight: 600; }
.hs { display: flex; gap: 12px; overflow-x: auto; padding: 0 16px 4px; scrollbar-width: none; }
.hs::-webkit-scrollbar { display: none; }
.rem { flex: 0 0 46%; background: var(--ios-card); border-radius: 14px; padding: 12px 14px; min-width: 0; }
.rem .n { font-size: 30px; font-weight: 700; color: var(--ios-red); margin: 2px 0; } .rem small { font-size: 13px; color: var(--ios-text-2); }
.vcard { margin: 0 16px 12px; border-radius: 16px; padding: 16px 18px; color: #f5e6c8; position: relative; overflow: hidden; border: 2px solid transparent; transition: transform .15s; }
.vcard.on { border-color: #f5d9a8; transform: scale(1.01); box-shadow: 0 8px 22px rgba(0,0,0,.18); }
.vcard::after { content: ''; position: absolute; right: -40px; top: -40px; width: 140px; height: 140px; border-radius: 50%; background: rgba(255,255,255,.08); }
.vrow { display: flex; justify-content: space-between; align-items: center; } .vn { font-size: 18px; font-weight: 700; }
.vp { font-size: 34px; font-weight: 700; margin: 6px 0 2px; } .vp small { font-size: 16px; }
.vd { font-size: 14px; } .vd2 { font-size: 12px; opacity: .75; margin-top: 4px; }
.sum b { font-size: 22px; color: var(--ios-red); }
.pay { padding: 30px 24px calc(24px + env(safe-area-inset-bottom)); text-align: center; }
.pp { font-size: 40px; font-weight: 700; margin: 8px 0; }
</style>
