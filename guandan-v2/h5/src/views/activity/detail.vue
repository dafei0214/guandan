<template>
  <div class="page no-tab">
    <NavBar />
    <template v-if="a">
      <div class="hero" :class="'t' + a.activityType">
        <span class="tag">{{ a.activityType === 1 ? a.groupSize + ' 人成团' : a.activityType === 3 ? '集赞解锁' : '限时领券' }}</span>
        <h2>{{ a.name }}</h2>
        <template v-if="a.activityType === 1">
          <div class="price"><small>拼团价 ¥</small>{{ Number(a.groupPrice) }}<del>原价 ¥{{ Number(a.originPrice) }}</del></div>
          <div class="cap">{{ a.cardName }} · {{ a.freeTimes }} 次免费畅玩 · 有效期 {{ a.validDays }} 天</div>
        </template>
        <template v-else>
          <div class="price">{{ a.couponName }}</div>
          <div v-if="a.activityType === 3" class="cap">邀请 {{ a.likeTarget }} 位好友点赞即可免费获得 · 每人限 {{ a.perLimit }} 次</div>
          <div v-else class="cap">每人限领 {{ a.perLimit }} 张<template v-if="a.remainStock != null"> · 剩余 {{ a.remainStock }} 张</template></div>
        </template>
        <div class="cap">{{ fmt(a.startTime, 'M月D日 HH:mm') }} - {{ fmt(a.endTime, 'M月D日 HH:mm') }}</div>
      </div>
      <template v-if="a.activityType === 1">
        <div class="section-title">可直接参团</div>
        <div v-for="t in teams" :key="t.id" class="card card-pad team" @click="$router.push('/group/' + t.id)">
          <div class="avs"><span v-for="m in t.members" :key="m.memberId" class="av">{{ m.nickname.slice(0, 1) }}</span><span v-for="i in t.groupSize - t.joinedCount" :key="'e' + i" class="av empty">?</span></div>
          <div class="main"><div><b>{{ t.leaderName }}</b> 的团</div><div class="footnote">还差 {{ t.groupSize - t.joinedCount }} 人 · {{ left(t.expireTime) }}后结束</div></div>
          <van-button size="small" round type="primary" @click.stop="pay.open('join', t.id)">去参团</van-button>
        </div>
        <div v-if="!teams.length" class="card card-pad caption">暂时没有待成团的队伍，发起一个邀请牌友吧。</div>
        <div class="section-title">拼团规则</div>
        <div class="card card-pad rules">
          <div>1. 发起拼团并支付拼团价，分享给牌友参团；</div>
          <div>2. {{ a.groupHours }} 小时内凑满 {{ a.groupSize }} 人即成团，会员卡自动发放到“会员中心”；</div>
          <div>3. 到期未成团，已支付金额自动原路退回；</div>
          <div>4. 每位成员可各自选择会员卡适用的基地。</div>
        </div>
      </template>
      <template v-if="a.activityType === 3">
        <div class="section-title">集赞规则</div>
        <div class="card card-pad rules">
          <div>1. 点击“发起集赞”生成你的集赞页，分享给牌友；</div>
          <div>2. 每位好友只能为你点赞 1 次，不能给自己点赞；</div>
          <div>3. 活动结束前集满 {{ a.likeTarget }} 个赞，优惠券自动发到“我的优惠券”；</div>
          <div>4. 到期未集满则本次集赞失效，可重新发起。</div>
        </div>
      </template>
      <div class="section-title">活动说明</div>
      <div class="card card-pad text">{{ a.description || '暂无说明' }}</div>
      <div style="height:80px" />
      <div class="bottom-bar">
        <van-button v-if="a.phase !== 1" round block disabled>{{ a.phase === 0 ? '活动未开始' : '活动已结束' }}</van-button>
        <van-button v-else-if="a.activityType === 1" round block type="primary" @click="pay.open('start', a.id)">¥{{ Number(a.groupPrice) }} 发起拼团</van-button>
        <van-button v-else-if="a.activityType === 3" round block type="primary" :loading="claiming" @click="startLike">{{ a.myClaimed >= a.perLimit ? '查看我的集赞' : '发起集赞' }}</van-button>
        <van-button v-else-if="a.myClaimed >= a.perLimit" round block disabled>已领取，去“我的优惠券”查看</van-button>
        <van-button v-else round block type="primary" :loading="claiming" :disabled="a.remainStock === 0" @click="claim">{{ a.remainStock === 0 ? '已领完' : '立即领取' }}</van-button>
      </div>
      <GroupPay ref="pay" @paid="id => $router.push('/group/' + id)" />
    </template>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showSuccessToast } from 'vant'
import dayjs from 'dayjs'
import { get, post } from '@/api/request'
import { fmt } from '@/utils'
import { getToken } from '@/utils/auth'
import NavBar from '@/components/NavBar.vue'
import GroupPay from '@/components/GroupPay.vue'
const route = useRoute(), router = useRouter()
const a = ref(null), teams = ref([]), claiming = ref(false), pay = ref(null)
const left = t => { const m = Math.max(0, dayjs(t).diff(dayjs(), 'minute')); return m >= 60 ? Math.floor(m / 60) + ' 小时' : m + ' 分钟' }
async function load() { const r = (await get('/app/activity/' + route.params.id)).data; a.value = r.activity; teams.value = r.teams || [] }
async function claim() {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  claiming.value = true
  try { const r = await post(`/app/activity/${a.value.id}/claim`); showSuccessToast(r.msg); load() } finally { claiming.value = false }
}
async function startLike() {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  claiming.value = true
  try { const t = (await post(`/app/activity/${a.value.id}/like/start`)).data; router.push('/like/' + t.id) } finally { claiming.value = false }
}
onMounted(load)
</script>
<style scoped>
.hero { padding: 20px; color: #fff; }
.hero.t1 { background: linear-gradient(135deg, #ff3b30, #ff6b5e); } .hero.t2 { background: linear-gradient(135deg, #af52de, #ff2d55); } .hero.t3 { background: linear-gradient(135deg, #ff9500, #ff2d55); }
.hero h2 { margin: 8px 0 6px; font-size: 22px; }
.tag { display: inline-block; font-size: 12px; padding: 2px 8px; border-radius: 10px; background: rgba(255,255,255,.25); }
.price { font-size: 34px; font-weight: 700; } .price small { font-size: 14px; font-weight: 500; } .price del { font-size: 14px; font-weight: 400; opacity: .75; margin-left: 10px; }
.hero.t2 .price, .hero.t3 .price { font-size: 20px; }
.cap { font-size: 13px; opacity: .9; margin-top: 4px; }
.team { display: flex; align-items: center; gap: 12px; }
.team .van-button { flex-shrink: 0; white-space: nowrap; }
.main { flex: 1; min-width: 0; }
.avs { display: flex; } .av { width: 32px; height: 32px; border-radius: 50%; background: var(--ios-red); color: #fff; font-size: 14px; font-weight: 600; display: flex; align-items: center; justify-content: center; border: 2px solid var(--ios-card); margin-left: -8px; }
.av:first-child { margin-left: 0; } .av.empty { background: var(--ios-fill); color: var(--ios-text-3); }
.rules > div { font-size: 14px; line-height: 1.7; color: var(--ios-text-2); }
.text { line-height: 1.65; white-space: pre-wrap; font-size: 15px; }
</style>
