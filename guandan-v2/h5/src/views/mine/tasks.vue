<template>
  <div class="page no-tab">
    <NavBar />
    <van-pull-refresh v-model="refreshing" @refresh="load">
      <template v-if="d">
        <div class="hero">
          <div class="r1">
            <div><div class="cap">我的掼豆</div><div class="bn">{{ d.beans }}</div></div>
            <van-button round size="small" class="sbtn" :disabled="d.signed" :loading="signing" @click="sign">{{ d.signed ? '今日已签到' : '签到 +' + todayBeans }}</van-button>
          </div>
          <div class="cap">已连续签到 {{ d.streak }} 天 · 累计 {{ d.total }} 天</div>
          <div class="days">
            <div v-for="x in d.days" :key="x.day" class="day" :class="{ on: x.signed, today: x.today }">
              <div class="db">{{ x.signed ? '✓' : '+' + x.beans }}</div>
              <span>{{ x.today ? '今天' : '第' + x.day + '天' }}</span>
            </div>
          </div>
        </div>
        <p class="footnote note">掼豆只能兑换优惠券，不计入段位积分，不可转让或提现。</p>
        <div class="section-title">做任务赚掼豆</div>
        <div class="card">
          <div v-for="t in d.tasks" :key="t.code" class="row">
            <div class="ti" :style="{ background: TI[t.code][1] }"><van-icon :name="TI[t.code][0]" /></div>
            <div class="main">
              <div><b>{{ t.name }}</b> <span class="bean">+{{ t.beans }}</span></div>
              <div class="footnote">{{ t.desc }}<template v-if="t.limit"> · 今日 {{ t.done }}/{{ t.limit }}</template></div>
            </div>
            <van-button v-if="t.finished" size="small" round disabled>已完成</van-button>
            <van-button v-else size="small" round plain type="primary" @click="$router.push(TI[t.code][2])">去完成</van-button>
          </div>
        </div>
        <div class="section-title">掼豆兑换</div>
        <div v-for="g in d.goods" :key="g.id" class="card card-pad good">
          <div class="gl"><b>{{ g.freeTimes }}</b><span>次免费</span></div>
          <div class="main">
            <div><b>{{ g.name }}</b></div>
            <div class="footnote">{{ g.description }}</div>
            <div class="footnote">有效期 {{ g.validDays }} 天{{ g.baseName ? ' · 限' + g.baseName : ' · 全部基地通用' }}</div>
          </div>
          <van-button size="small" round type="primary" :disabled="d.beans < g.beanPrice" @click="exchange(g)">{{ g.beanPrice }} 豆</van-button>
        </div>
        <van-empty v-if="!d.goods.length" description="暂无可兑换的优惠券" />
        <div class="section-title">掼豆明细</div>
        <div class="card">
          <div v-for="l in logs" :key="l.id" class="log">
            <div class="main"><div class="ellipsis">{{ l.remark }}</div><div class="footnote">{{ fmt(l.createTime) }} · 余额 {{ l.afterBeans }}</div></div>
            <b :class="l.changeBeans > 0 ? 'g' : 'r'">{{ l.changeBeans > 0 ? '+' : '' }}{{ l.changeBeans }}</b>
          </div>
          <div v-if="more" class="more" @click="loadLogs()">查看更多</div>
          <van-empty v-if="!logs.length" description="还没有掼豆记录" />
        </div>
      </template>
    </van-pull-refresh>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { showConfirmDialog, showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import { fmt } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const TI = { MATCH: ['friends-o', '#ff3b30', '/match'], REVIEW: ['star-o', '#ff9500', '/match/my'], READ: ['description', '#34c759', '/school'], EVENT: ['flag-o', '#007aff', '/event'] }
const d = ref(null), logs = ref([]), more = ref(false), refreshing = ref(false), signing = ref(false)
let page = 1
const todayBeans = computed(() => d.value?.days.find(x => x.today)?.beans || 0)
async function loadLogs(reset) {
  if (reset) { page = 1; logs.value = [] }
  const r = (await get('/app/growth/logs', { pageNum: page, pageSize: 10 })).data
  logs.value.push(...r.records); more.value = r.hasMore; page++
}
async function load() {
  try { d.value = (await get('/app/growth')).data; await loadLogs(true) } finally { refreshing.value = false }
}
async function sign() {
  signing.value = true
  try { const r = await post('/app/growth/sign'); showSuccessToast(r.msg); load() } finally { signing.value = false }
}
async function exchange(g) {
  await showConfirmDialog({ title: '确认兑换', message: `使用 ${g.beanPrice} 掼豆兑换「${g.name}」？` })
  const r = await post('/app/growth/exchange/' + g.id); showSuccessToast(r.msg); load()
}
onMounted(load)
</script>
<style scoped>
.hero { margin: 12px 16px 0; border-radius: 18px; padding: 18px 16px 14px; color: #fff; background: linear-gradient(135deg, #ff9f0a, #ff3b30); }
.r1 { display: flex; justify-content: space-between; align-items: center; }
.cap { font-size: 13px; opacity: .9; } .bn { font-size: 40px; font-weight: 700; font-variant-numeric: tabular-nums; line-height: 1.1; }
.sbtn { background: #fff !important; color: #ff3b30 !important; border: none !important; font-weight: 600; flex-shrink: 0; white-space: nowrap; }
.days { display: grid; grid-template-columns: repeat(7, 1fr); gap: 6px; margin-top: 14px; }
.day { display: flex; flex-direction: column; align-items: center; gap: 4px; font-size: 11px; opacity: .85; }
.db { width: 100%; aspect-ratio: 1; max-width: 40px; border-radius: 10px; background: rgba(255,255,255,.2); display: flex; align-items: center; justify-content: center; font-size: 12px; font-weight: 600; }
.day.on .db { background: #fff; color: #ff3b30; } .day.today { opacity: 1; font-weight: 600; } .day.today .db { outline: 2px solid #fff; }
.note { margin: 8px 20px 0; }
.row { display: flex; align-items: center; gap: 12px; padding: 12px 16px; position: relative; }
.row + .row::before, .log + .log::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.ti { width: 36px; height: 36px; border-radius: 10px; color: #fff; font-size: 19px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.main { flex: 1; min-width: 0; } .bean { color: var(--ios-orange); font-weight: 600; font-size: 14px; }
.row .van-button, .good .van-button { flex-shrink: 0; white-space: nowrap; }
.good { display: flex; align-items: center; gap: 12px; }
.gl { width: 64px; height: 64px; border-radius: 12px; background: rgba(255, 59, 48, .1); color: var(--ios-red); display: flex; flex-direction: column; align-items: center; justify-content: center; flex-shrink: 0; }
.gl b { font-size: 24px; line-height: 1; } .gl span { font-size: 11px; margin-top: 3px; }
.log { display: flex; align-items: center; gap: 10px; padding: 12px 16px; position: relative; }
.log b { font-size: 17px; font-variant-numeric: tabular-nums; }
.r { color: var(--ios-red); } .g { color: var(--ios-green); }
.more { text-align: center; padding: 12px; color: var(--ios-red); font-size: 14px; border-top: .5px solid var(--ios-sep); }
</style>
