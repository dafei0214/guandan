<template>
  <div class="page no-tab">
    <NavBar title="预约陪打" />
    <template v-if="c">
      <div class="card card-pad who">
        <img :src="c.avatar" class="av" />
        <div class="main"><b>{{ c.name }}</b><div class="footnote">{{ c.levelName }} · ¥{{ price }}/小时 · {{ minH }} 小时起</div></div>
      </div>

      <div class="section-title">选择日期</div>
      <div class="days">
        <div v-for="x in days" :key="x.date" class="day" :class="{ on: date === x.date }" @click="pickDate(x.date)">
          <span>{{ x.label }}</span><b>{{ x.md }}</b>
        </div>
      </div>
      <van-empty v-if="!days.length" image-size="60" description="近期没有可预约的日期" />

      <template v-if="date">
        <div class="section-title">开始时间 <span class="footnote">灰色为已约或不可选</span></div>
        <div class="slots">
          <div v-for="s in slots" :key="s.t" class="slot" :class="{ on: start === s.t, dis: s.dis }" @click="!s.dis && (start = s.t)">{{ s.t }}</div>
        </div>
        <div class="section-title">时长</div>
        <van-cell-group inset>
          <van-cell title="陪打时长" :label="start ? `${start} - ${endTime}` : '请先选开始时间'">
            <template #value><van-stepper v-model="hours" :min="minH" :max="maxAllowed" integer /></template>
          </van-cell>
        </van-cell-group>
      </template>

      <div class="section-title">地点与联系方式</div>
      <van-cell-group inset>
        <van-field v-model="area" is-link readonly label="陪打区域" placeholder="选择区域" @click="showArea = true" />
        <van-field v-model="address" label="具体地点" placeholder="如：新街口掼蛋竞技馆 A3 桌 / 线上语音" maxlength="100" />
        <van-field v-model="phone" type="tel" label="联系电话" placeholder="默认使用注册手机号" maxlength="11" />
        <van-field v-model="remark" type="textarea" rows="2" autosize label="备注" placeholder="水平、人数、想练什么（选填）" maxlength="200" />
      </van-cell-group>
      <p class="footnote" style="margin:8px 32px">支付后等待陪打师确认；陪打师拒绝或开始前未确认将全额退款。确认后开始前 {{ cancelHours }} 小时内不能自行取消。</p>
      <div style="height:84px" />
      <div class="bottom-bar row">
        <div class="sum"><span class="footnote">合计</span><b>¥{{ total }}</b></div>
        <van-button round type="primary" style="flex:1" :disabled="!date || !start" :loading="creating" @click="submit">提交并支付</van-button>
      </div>
      <van-action-sheet v-model:show="showArea" :actions="areas.map(a => ({ name: a }))" cancel-text="取消" @select="a => { area = a.name; showArea = false }" />
      <PaySheet v-model:show="showPay" :amount="order?.amount" :title="'陪打预约 · ' + c.name" :desc="`${date} ${start} 起 ${hours} 小时`" :loading="paying" @pay="pay" />
    </template>
  </div>
</template>
<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import NavBar from '@/components/NavBar.vue'
import PaySheet from '@/components/PaySheet.vue'
const route = useRoute(), router = useRouter()
const c = ref(null), lv = ref(null), busy = ref([])
const date = ref(''), start = ref(''), hours = ref(2), area = ref(''), address = ref(''), phone = ref(''), remark = ref('')
const showArea = ref(false), showPay = ref(false), creating = ref(false), paying = ref(false), order = ref(null)
const cancelHours = 2, advance = 60, bookDays = 14
const price = computed(() => Number(lv.value?.priceHour || c.value?.priceHour || 0))
const minH = computed(() => lv.value?.minHours || 2), maxH = computed(() => lv.value?.maxHours || 6)
const areas = computed(() => (c.value?.areas || '').split(/[,，、]/).filter(Boolean))
const toMin = t => { const [h, m] = t.split(':').map(Number); return h * 60 + m }
const toT = m => String(Math.floor(m / 60)).padStart(2, '0') + ':' + String(m % 60).padStart(2, '0')
const days = computed(() => {
  if (!c.value) return []
  const wd = c.value.weekdays.split(',').map(Number), out = []
  for (let i = 0; i <= bookDays; i++) {
    const d = dayjs().add(i, 'day'), w = d.day() === 0 ? 7 : d.day()
    if (!wd.includes(w)) continue
    if (i === 0 && dayjs().add(advance, 'minute').format('HH:mm') > toT(toMin(c.value.timeEnd) - minH.value * 60)) continue
    out.push({ date: d.format('YYYY-MM-DD'), md: d.format('M/D'), label: i === 0 ? '今天' : i === 1 ? '明天' : '周' + '日一二三四五六'[d.day()] })
  }
  return out
})
function overlaps(s, e) { return busy.value.some(b => s < toMin(b.end) && toMin(b.start) < e) }
const slots = computed(() => {
  if (!c.value || !date.value) return []
  const ws = toMin(c.value.timeStart), we = toMin(c.value.timeEnd), out = []
  const earliest = date.value === dayjs().format('YYYY-MM-DD') ? dayjs().add(advance, 'minute') : null
  for (let m = ws; m + minH.value * 60 <= we; m += 60) {
    const past = earliest && dayjs(date.value + ' ' + toT(m)).isBefore(earliest)
    out.push({ t: toT(m), dis: past || overlaps(m, m + minH.value * 60) })
  }
  return out
})
const maxAllowed = computed(() => {
  if (!start.value) return maxH.value
  const s = toMin(start.value); let h = minH.value
  while (h < maxH.value && s + (h + 1) * 60 <= toMin(c.value.timeEnd) && !overlaps(s, s + (h + 1) * 60)) h++
  return h
})
const endTime = computed(() => start.value ? toT(toMin(start.value) + hours.value * 60) : '')
const total = computed(() => (price.value * hours.value).toFixed(2).replace(/\.00$/, ''))
watch(maxAllowed, v => { if (hours.value > v) hours.value = v })
async function pickDate(d) {
  date.value = d; start.value = ''
  busy.value = (await get(`/app/coach/${c.value.id}/busy`, { date: d })).data || []
}
async function submit() {
  creating.value = true
  try {
    order.value = (await post('/app/coach/bookings', { coachId: c.value.id, date: date.value, startTime: start.value, hours: hours.value, area: area.value, address: address.value, phone: phone.value, remark: remark.value })).data
    showPay.value = true
  } finally { creating.value = false }
}
async function pay(ch) {
  paying.value = true
  try {
    await post(`/app/coach/bookings/${order.value.bookingNo}/pay?channel=${ch}`)
    showPay.value = false; showSuccessToast('支付成功，等待陪打师确认'); router.replace('/mine/coach-bookings')
  } finally { paying.value = false }
}
onMounted(async () => {
  const d = (await get('/app/coach/' + route.params.id)).data
  c.value = d.coach; lv.value = d.level; hours.value = d.level?.minHours || 2
  area.value = areas.value[0] || ''
  if (days.value.length) pickDate(days.value[0].date)
})
</script>
<style scoped>
.who { display: flex; gap: 12px; align-items: center; } .av { width: 52px; height: 52px; border-radius: 50%; object-fit: cover; } .main { flex: 1; min-width: 0; }
.days { display: flex; gap: 8px; padding: 0 16px; overflow-x: auto; scrollbar-width: none; }
.day { flex: 0 0 60px; padding: 8px 0; border-radius: 12px; background: var(--ios-card); text-align: center; display: flex; flex-direction: column; gap: 2px; }
.day span { font-size: 12px; color: var(--ios-text-2); } .day b { font-size: 16px; }
.day.on { background: var(--ios-red); color: #fff; } .day.on span { color: rgba(255,255,255,.85); }
.slots { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; padding: 0 16px; }
.slot { padding: 10px 0; text-align: center; border-radius: 10px; background: var(--ios-card); font-size: 15px; font-variant-numeric: tabular-nums; }
.slot.on { background: var(--ios-red); color: #fff; font-weight: 600; } .slot.dis { color: var(--ios-text-3); background: var(--ios-fill); text-decoration: line-through; }
.row { display: flex; align-items: center; gap: 12px; }
.sum { display: flex; flex-direction: column; } .sum b { color: var(--ios-red); font-size: 22px; }
</style>
