<template>
  <div class="page">
    <div class="large-title">我的<van-icon name="setting-o" size="24" color="var(--ios-red)" @click="go('/mine/settings')" /></div>
    <van-pull-refresh v-model="refreshing" @refresh="refresh">
      <div class="card card-pad me" @click="go(user.member ? '/member/' + user.member.id : '/login')">
        <div class="av" :style="{ background: m ? RANK_COLORS[m.rankLevel] : 'var(--ios-fill)' }">
          <img v-if="m && m.avatar" :src="m.avatar" /><template v-else>{{ m ? m.nickname.slice(0, 1) : '' }}</template><van-icon v-if="!m" name="user-o" />
        </div>
        <div class="info">
          <template v-if="m">
            <div class="nm">{{ m.nickname }} <span class="footnote">个人主页</span></div>
            <div class="chips"><span class="chip" :style="{ color: RANK_COLORS[m.rankLevel] }"><van-icon name="medal" />&nbsp;{{ RANKS[m.rankLevel] }}</span><span class="footnote">{{ maskPhone(m.phone) }}</span></div>
          </template>
          <template v-else><div class="nm">登录 / 注册</div><div class="caption">登录后约搭子、报名赛事、开通会员</div></template>
        </div>
        <van-icon name="arrow" color="var(--ios-text-3)" />
      </div>
      <div class="card stats">
        <div @click="go('/mine/member')"><b>{{ user.cardRemain }}</b><span>剩余次数</span></div>
        <div @click="go('/mine/coupons')"><b>{{ user.couponCount }}</b><span>优惠券</span></div>
        <div @click="go('/mine/points')"><b>{{ m ? m.points : 0 }}</b><span>积分</span></div>
        <div @click="go('/mine/wallet')"><b>{{ m ? Number(m.balance || 0) : 0 }}</b><span>余额</span></div>
      </div>
      <div class="card card-pad sign" @click="go(user.member ? '/mine/tasks' : '/login')">
        <div class="si"><van-icon name="gold-coin" /></div>
        <div class="info"><b>每日签到领掼豆</b><div class="footnote">掼豆 {{ m ? m.beans || 0 : 0 }} · 做任务攒豆，兑换免费畅玩券</div></div>
        <span class="sb">去签到</span>
      </div>
      <div class="vip" @click="go('/mine/member')">
        <div><div class="vt">掼蛋会员卡</div><div class="vs">985 元尊享卡 · 211 元畅玩卡，按基地享免费次数</div></div>
        <span class="vb">{{ user.cardRemain ? '查看' : '开通' }}</span>
      </div>
      <div class="card card-pad grid">
        <div v-for="g in grids" :key="g.t" @click="go(g.to)">
          <div class="gi" :style="{ background: g.c }"><van-icon :name="g.i" /></div><span>{{ g.t }}</span>
        </div>
      </div>
      <van-cell-group inset>
        <van-cell v-if="user.ownerBases.length" icon="scan" title="基地核销（老板端）" is-link to="/mine/owner" :value="user.ownerBases[0].name" />
        <van-cell icon="chart-trending-o" title="成长档案与年度战报" is-link :to="user.member ? '/mine/growth' : '/login'" value="曲线 · 证书 · 海报" />
        <van-cell icon="bag-o" title="我的订单与核销" is-link :to="user.member ? '/mine/merchant-orders' : '/login'" value="套餐码 · 退费" />
        <van-cell icon="good-job-o" title="集赞领券" is-link to="/activity/likes" value="好友助力" />
        <van-cell icon="service-o" title="我的陪打预约" is-link :to="user.member ? '/mine/coach-bookings' : '/login'" value="预约 · 评价" />
        <van-cell icon="medal-o" title="陪打工作台" is-link :to="user.member ? '/mine/coach' : '/login'" value="入驻 · 接单" />
        <van-cell icon="chat-o" title="消息通知" is-link to="/mine/messages"><template #value><van-badge v-if="user.unread" :content="user.unread" /></template></van-cell>
        <van-cell icon="shield-o" title="约局信用分" is-link :to="user.member ? '/mine/credit' : '/login'"><template #value><span :style="{ color: credit >= 90 ? 'var(--ios-green)' : credit >= 80 ? 'var(--ios-orange)' : 'var(--ios-red)' }">{{ user.member ? credit : '' }}</span></template></van-cell>
        <van-cell icon="friends-o" title="我的牌友" is-link :to="user.member ? '/mine/friends' : '/login'" value="关注 · 常约牌友" />
        <van-cell icon="calendar-o" title="我的牌桌预约" is-link to="/mine/bookings" />
        <van-cell icon="orders-o" title="开卡记录" is-link to="/mine/orders" />
        <van-cell icon="cluster-o" title="俱乐部与连锁门店" is-link to="/orgs" />
        <van-cell icon="certificate" title="认证讲师与裁判" is-link to="/instructors" />
        <van-cell icon="add-square" title="俱乐部 / 门店入驻" is-link :to="user.member ? '/mine/org-apply' : '/login'" />
        <van-cell icon="shop-o" title="基地入驻" is-link to="/mine/apply" />
        <van-cell icon="shop-collect-o" title="商家工作台" label="周边商家入驻、商品核销与结算" is-link to="/mine/merchant" />
        <van-cell icon="location-o" title="合作基地" is-link to="/bases" />
      </van-cell-group>
      <p class="footnote" style="text-align:center;margin:18px 0">倡导健康竞技 · 纯积分段位服务</p>
    </van-pull-refresh>
    <TabBar />
  </div>
</template>
<script setup>
defineOptions({ name: 'Mine' })
import { computed, onActivated, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { RANKS, RANK_COLORS } from '@/utils'
import TabBar from '@/components/TabBar.vue'
const router = useRouter(), user = useUserStore()
const m = computed(() => user.member)
const credit = computed(() => user.member?.creditScore ?? 100)
const refreshing = ref(false)
const maskPhone = p => (p ? p.replace(/(\d{3})\d{4}(\d{4})/, '$1****$2') : '')
const go = to => router.push(to)
const grids = [
  { t: '我的钱包', i: 'balance-o', c: 'linear-gradient(135deg,#ffb340,#ff3b30)', to: '/mine/wallet' },
  { t: '核销码', i: 'qr', c: 'linear-gradient(135deg,#ff6b5e,#ff3b30)', to: '/mine/code' },
  { t: '我的约局', i: 'friends-o', c: 'linear-gradient(135deg,#5ac8fa,#007aff)', to: '/match/my' },
  { t: '赛事课程', i: 'flag-o', c: 'linear-gradient(135deg,#7ee08a,#34c759)', to: '/mine/events' },
  { t: '段位积分', i: 'medal-o', c: 'linear-gradient(135deg,#ffd60a,#ff9500)', to: '/mine/points' },
  { t: '邀请有礼', i: 'gift-o', c: 'linear-gradient(135deg,#d08cff,#af52de)', to: '/mine/invite' },
  { t: '优惠券', i: 'coupon-o', c: 'linear-gradient(135deg,#ff9f6b,#ff6b2c)', to: '/mine/coupons' },
  { t: '会员中心', i: 'vip-card-o', c: 'linear-gradient(135deg,#d4a35a,#a8742f)', to: '/mine/member' },
  { t: '排行榜', i: 'bar-chart-o', c: 'linear-gradient(135deg,#64d2ff,#30b0c7)', to: '/ranking' },
  { t: '签到掼豆', i: 'gold-coin-o', c: 'linear-gradient(135deg,#ffb340,#ff9500)', to: '/mine/tasks' },
  { t: '活动专区', i: 'fire-o', c: 'linear-gradient(135deg,#ff6b8a,#ff2d55)', to: '/activity' },
  { t: '我的拼团', i: 'cluster-o', c: 'linear-gradient(135deg,#ff8a65,#ff5722)', to: '/activity/my' },
  { t: '掼蛋学堂', i: 'notes-o', c: 'linear-gradient(135deg,#7ee08a,#28a745)', to: '/school' },
  { t: '周边商城', i: 'shop-o', c: 'linear-gradient(135deg,#ff9f0a,#ff6b2c)', to: '/mall' },
  { t: '套餐订单', i: 'bag-o', c: 'linear-gradient(135deg,#64d2ff,#007aff)', to: '/mine/merchant-orders' },
  { t: '记分本', i: 'records-o', c: 'linear-gradient(135deg,#7ee08a,#34c759)', to: '/score' }
]
async function refresh() { try { await user.load() } finally { refreshing.value = false } }
onActivated(refresh)
</script>
<style scoped>
.me { display: flex; align-items: center; gap: 14px; }
.av { width: 62px; height: 62px; border-radius: 50%; color: #fff; font-size: 26px; font-weight: 600; display: flex; align-items: center; justify-content: center; overflow: hidden; flex-shrink: 0; }
.av img { width: 100%; height: 100%; object-fit: cover; } .av .van-icon { color: var(--ios-text-3); }
.info { flex: 1; min-width: 0; } .nm { font-size: 20px; font-weight: 600; margin-bottom: 4px; }
.chips { display: flex; gap: 8px; align-items: center; }
.stats { display: grid; grid-template-columns: repeat(4, 1fr); padding: 14px 0; }
.stats > div { display: flex; flex-direction: column; align-items: center; gap: 2px; }
.stats > div + div { border-left: .5px solid var(--ios-sep); }
.stats b { font-size: 20px; font-variant-numeric: tabular-nums; } .stats span { font-size: 12px; color: var(--ios-text-2); }
.sign { display: flex; align-items: center; gap: 12px; }
.si { width: 40px; height: 40px; border-radius: 50%; background: rgba(255, 149, 0, .14); color: var(--ios-orange); font-size: 22px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.sb { flex-shrink: 0; white-space: nowrap; padding: 6px 14px; border-radius: 16px; background: linear-gradient(120deg, #ff9f0a, #ff3b30); color: #fff; font-weight: 600; font-size: 13px; }
.vip { margin: 0 16px 12px; border-radius: 14px; padding: 14px 16px; display: flex; align-items: center; gap: 10px; background: linear-gradient(120deg, #2c2c2e, #48484a); color: #f5d9a8; }
.vt { font-size: 17px; font-weight: 700; } .vs { font-size: 12px; opacity: .8; margin-top: 2px; }
.vb { margin-left: auto; flex-shrink: 0; padding: 6px 14px; border-radius: 16px; background: linear-gradient(120deg, #f5d9a8, #d4a35a); color: #3a2a10; font-weight: 600; font-size: 13px; }
.grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px 0; }
.grid > div { display: flex; flex-direction: column; align-items: center; gap: 6px; font-size: 12px; }
.gi { width: 42px; height: 42px; border-radius: 11px; color: #fff; font-size: 22px; display: flex; align-items: center; justify-content: center; }
</style>
