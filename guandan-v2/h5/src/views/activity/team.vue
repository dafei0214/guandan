<template>
  <div class="page no-tab">
    <NavBar />
    <template v-if="t">
      <div class="card card-pad head" @click="$router.push('/activity/' + a.id)">
        <div class="ic"><van-icon name="vip-card" /></div>
        <div class="main">
          <b>{{ a.name }}</b>
          <div class="footnote">{{ a.cardName }} · {{ a.freeTimes }} 次 / {{ a.validDays }} 天</div>
          <div class="price">¥{{ Number(a.groupPrice) }} <del class="footnote">¥{{ Number(a.originPrice) }}</del></div>
        </div>
        <van-icon name="arrow" color="var(--ios-text-3)" />
      </div>
      <div class="card card-pad st">
        <div class="stt" :class="'s' + t.status">{{ title }}</div>
        <div class="caption">{{ sub }}</div>
        <div class="slots">
          <div v-for="m in t.members" :key="m.memberId" class="slot">
            <div class="av" :style="{ background: RANK_COLORS[m.rankLevel] || 'var(--ios-red)' }">{{ m.nickname.slice(0, 1) }}<span v-if="m.leader" class="lead">团长</span></div>
            <span class="footnote ellipsis">{{ m.nickname }}</span>
          </div>
          <div v-for="i in Math.max(0, t.groupSize - t.joinedCount)" :key="'e' + i" class="slot">
            <div class="av empty">?</div><span class="footnote">待加入</span>
          </div>
        </div>
        <div class="footnote">团号 {{ t.teamNo }}</div>
      </div>
      <div class="card card-pad caption">邀请规则：{{ a.groupHours }} 小时内凑满 {{ t.groupSize }} 人成团，每人各自选择适用基地；未成团自动全额退款。</div>
      <div style="height:80px" />
      <div class="bottom-bar">
        <template v-if="t.status === 0 && !expired">
          <van-button v-if="joined" round block type="primary" icon="share-o" @click="share">邀请牌友参团</van-button>
          <van-button v-else round block type="primary" @click="pay.open('join', t.id)">¥{{ Number(a.groupPrice) }} 立即参团</van-button>
        </template>
        <van-button v-else-if="t.status === 1 && joined" round block type="primary" to="/mine/member">去会员中心查看会员卡</van-button>
        <van-button v-else round block type="primary" plain @click="$router.push('/activity/' + a.id)">自己发起一个拼团</van-button>
      </div>
      <GroupPay ref="pay" @paid="load" />
    </template>
  </div>
</template>
<script setup>
import { copyText } from '@/utils/clipboard'
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { showDialog, showToast } from 'vant'
import dayjs from 'dayjs'
import { get } from '@/api/request'
import { RANK_COLORS } from '@/utils'
import NavBar from '@/components/NavBar.vue'
import GroupPay from '@/components/GroupPay.vue'
const route = useRoute()
const t = ref(null), a = ref(null), joined = ref(false), pay = ref(null), now = ref(dayjs())
const timer = setInterval(() => (now.value = dayjs()), 1000)
onUnmounted(() => clearInterval(timer))
const expired = computed(() => t.value && dayjs(t.value.expireTime).isBefore(now.value))
const countdown = computed(() => {
  const s = Math.max(0, dayjs(t.value.expireTime).diff(now.value, 'second'))
  const p = n => String(n).padStart(2, '0')
  return `${p(Math.floor(s / 3600))}:${p(Math.floor((s % 3600) / 60))}:${p(s % 60)}`
})
const title = computed(() => (t.value.status === 1 ? '拼团成功' : t.value.status === 2 || expired.value ? '拼团未成功' : `还差 ${t.value.groupSize - t.value.joinedCount} 人成团`))
const sub = computed(() => (t.value.status === 1 ? '会员卡已发放给每位成员' : t.value.status === 2 || expired.value ? '已支付的金额已原路退回' : `剩余 ${countdown.value}，快邀请牌友加入`))
async function load() { const r = (await get('/app/activity/team/' + route.params.teamId)).data; t.value = r.team; a.value = r.activity; joined.value = r.joined }
async function share() {
  const url = location.href.split('#')[0] + '#/group/' + t.value.id
  const text = `我在拼【${a.value.name}】，¥${Number(a.value.groupPrice)} 开通${a.value.cardName}，还差 ${t.value.groupSize - t.value.joinedCount} 人：${url}`
  try { if (navigator.share) { await navigator.share({ title: a.value.name, text, url }); return } } catch { /* 用户取消 */ }
  const ok = await copyText(text, '链接已复制，发给牌友吧')
  if (!ok) showDialog({ title: '复制下方链接分享', message: text })
}
onMounted(load)
</script>
<style scoped>
.head { display: flex; align-items: center; gap: 12px; margin-top: 12px; }
.ic { width: 54px; height: 54px; border-radius: 12px; background: linear-gradient(135deg, #d4a35a, #a8742f); color: #fff; font-size: 28px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.main { flex: 1; min-width: 0; } .price { color: var(--ios-red); font-weight: 700; font-size: 18px; margin-top: 2px; }
.st { text-align: center; padding: 20px 16px; }
.stt { font-size: 22px; font-weight: 700; } .stt.s0 { color: var(--ios-red); } .stt.s1 { color: var(--ios-green); } .stt.s2 { color: var(--ios-text-2); }
.slots { display: flex; justify-content: center; gap: 18px; margin: 18px 0 12px; flex-wrap: wrap; }
.slot { display: flex; flex-direction: column; align-items: center; gap: 6px; width: 60px; }
.av { width: 52px; height: 52px; border-radius: 50%; color: #fff; font-size: 20px; font-weight: 600; display: flex; align-items: center; justify-content: center; position: relative; }
.av.empty { background: var(--ios-fill); color: var(--ios-text-3); border: 1.5px dashed var(--ios-text-3); }
.lead { position: absolute; bottom: -6px; left: 50%; transform: translateX(-50%); font-size: 10px; background: var(--ios-orange); color: #fff; padding: 0 5px; border-radius: 6px; white-space: nowrap; }
.slot .footnote { max-width: 60px; }
</style>
