<template>
  <div>
    <div class="card card-pad caption">已到店的牌桌预约在这里结算台费：本基地默认{{ d.feeMode === 2 ? `按局计费（¥${Number(d.gamePrice || 0)}/局）` : '按小时计费（按牌桌每小时价格）' }}。可推送给会员线上支付（余额或微信），也可登记线下已收或免收。</div>
    <div v-for="b in d.bookings" :key="b.id" class="card card-pad bk">
      <div class="top"><b>{{ b.memberName }} · {{ b.tableName }}</b><span class="chip" :class="FS[b.feeStatus || 0][1]">{{ FS[b.feeStatus || 0][0] }}</span></div>
      <div class="footnote">{{ b.bookDate }} {{ b.slot }} · {{ b.bookingNo }}</div>
      <div v-if="b.feeStatus" class="footnote">台费 {{ b.feeQty }} {{ b.feeMode === 2 ? '局' : '小时' }} · ¥{{ Number(b.feeAmount) }}</div>
      <div v-if="!b.feeStatus || b.feeStatus === 1" class="acts">
        <van-button size="small" round type="primary" @click="open(b)">{{ b.feeStatus === 1 ? '修改台费' : '结算台费' }}</van-button>
      </div>
    </div>
    <van-empty v-if="!d.bookings.length" description="近 3 天没有已到店的预约" />
    <van-popup v-model:show="show" round position="bottom" closeable>
      <div v-if="cur" class="pop">
        <div class="caption">{{ cur.memberName }} · {{ cur.tableName }} · {{ cur.slot }}</div>
        <div class="segment" style="margin:12px 0">
          <div :class="{ on: mode === 1 }" @click="mode = 1">按小时</div>
          <div :class="{ on: mode === 2 }" @click="mode = 2">按局</div>
        </div>
        <van-cell-group inset style="margin:0">
          <van-field v-model="qty" type="number" :label="mode === 2 ? '局数' : '小时数'" :placeholder="mode === 2 ? '如 6' : '如 3.5'" />
        </van-cell-group>
        <div class="btns">
          <van-button round block type="primary" :loading="busy" @click="submit(1)">推送给会员支付</van-button>
          <van-button round block plain type="primary" :loading="busy" @click="submit(3)">线下已收款</van-button>
          <van-button round block plain :loading="busy" @click="submit(4)">本次免收</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>
<script setup>
import { ref, watch } from 'vue'
import { showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
const props = defineProps({ baseId: Number })
const FS = { 0: ['未结算', 'orange'], 1: ['待会员支付', 'blue'], 2: ['已支付', 'green'], 3: ['线下已收', 'green'], 4: ['免收', 'gray'] }
const d = ref({ bookings: [], feeMode: 1 }), show = ref(false), cur = ref(null), mode = ref(1), qty = ref(''), busy = ref(false)
async function load() { if (props.baseId) d.value = (await get('/app/owner/fees', { baseId: props.baseId })).data }
function hours(slot) { const m = /(\d+):(\d+)\D+(\d+):(\d+)/.exec(slot || ''); return m ? Math.max(1, (m[3] * 60 + +m[4] - m[1] * 60 - +m[2]) / 60) : '' }
function open(b) { cur.value = b; mode.value = b.feeMode || d.value.feeMode || 1; qty.value = b.feeQty || (mode.value === 1 ? hours(b.slot) : ''); show.value = true }
async function submit(action) {
  busy.value = true
  try {
    const r = await post('/app/owner/fees/' + cur.value.id, { baseId: props.baseId, mode: mode.value, qty: qty.value ? Number(qty.value) : null, action })
    showSuccessToast(action === 1 ? '已推送给会员' : r.msg); show.value = false; load()
  } finally { busy.value = false }
}
watch(() => props.baseId, load, { immediate: true })
defineExpose({ load })
</script>
<style scoped>
.bk { display: flex; flex-direction: column; gap: 4px; }
.top { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
.acts { display: flex; justify-content: flex-end; margin-top: 4px; }
.pop { padding: 26px 16px calc(16px + env(safe-area-inset-bottom)); }
.btns { display: flex; flex-direction: column; gap: 10px; margin-top: 16px; }
</style>
