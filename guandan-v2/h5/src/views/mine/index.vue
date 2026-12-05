<template>
  <div class="page mine-page">
    <div class="top-bg" />
    <van-pull-refresh v-model="refreshing" @refresh="refresh">
      <!-- 顶部头像与设置 -->
      <div class="me-hd">
        <div class="me-left" @click="go(user.member ? '/member/' + user.member.id : '/login')">
          <div class="av" :style="{ background: m ? RANK_COLORS[m.rankLevel] : '#e2e8f0' }">
            <img v-if="m && m.avatar" :src="m.avatar" alt="" />
            <template v-else-if="m">{{ (m.nickname || '牌').slice(0, 1) }}</template>
            <van-icon v-else name="user-o" color="#64748b" />
          </div>
          <div class="who">
            <template v-if="m">
              <div class="nm">{{ m.nickname }}</div>
              <div class="ph"><van-icon name="phone-o" size="13" /> {{ maskPhone(m.phone) || '已登录 · 个人主页' }}</div>
            </template>
            <template v-else>
              <div class="nm">登录 / 注册</div>
              <div class="ph">登录后约掼蛋、执裁办赛、领掼豆</div>
            </template>
          </div>
        </div>
        <div class="hd-ops">
          <van-badge :content="user.unread || ''" max="99">
            <van-icon name="bell" size="21" color="#334155" @click="go('/mine/messages')" />
          </van-badge>
          <van-icon name="setting-o" size="22" color="#334155" @click="go('/mine/settings')" />
        </div>
      </div>

      <!-- 借鉴截图3：五星会员成长卡片（lv.N → lv.N+1 进度条 + 掼豆|掼蛋等级|积分） -->
      <div class="vip-card" @click="go('/mine/member')">
        <div class="vip-wm">VIP</div>
        <div class="vip-stars">
          <van-icon v-for="i in 5" :key="i" name="star" :class="i <= vipStars ? 'st-on' : 'st-off'" />
          <span class="vip-title">会员</span>
          <span class="vip-chip">{{ user.cardRemain >= 9000 ? '不限次卡' : (user.cardRemain ? `余 ${user.cardRemain} 次` : '开通场馆卡') }} ›</span>
        </div>
        <div class="vip-lv-row">
          <span>lv.{{ vipLv }}</span>
          <span>lv.{{ vipLv + 1 }}</span>
        </div>
        <div class="vip-bar"><i :style="{ width: expPct + '%' }" /></div>
        <div class="vip-exp">{{ curExp }}/{{ nextExp }}成长值 · 再获 {{ Math.max(0, nextExp - curExp) }} 升级</div>
        <div class="vip-metrics">
          <div @click.stop="go('/mine/tasks')">
            <span>掼豆</span>
            <b>{{ m ? m.beans || 0 : 0 }}</b>
          </div>
          <div @click.stop="go('/mine/points')">
            <span>掼蛋等级</span>
            <b>{{ m ? (RANKS[m.rankLevel] || '专业1级') : '未评定' }}</b>
          </div>
          <div @click.stop="go('/mine/points')">
            <span>积分</span>
            <b>{{ m ? m.points || 0 : 0 }}</b>
          </div>
        </div>
      </div>

      <!-- 借鉴截图3：高转化邀请好友横幅（受首审灰度开关控制） -->
      <div v-if="comp.modules.promo" class="invite-banner" @click="go(user.member ? '/mine/invite' : '/login')">
        <span class="ib-text">邀请好友注册领取 <b>{{ user.inviteBannerBeans || 100 }}</b> 掼豆</span>
        <span class="ib-btn">立即分享</span>
      </div>

      <!-- 借鉴截图3：高频 8 宫格（完整透出红圈 6 项：订单/裁判/俱乐部/约掼蛋 + 加入协会/地址簿/商家入驻/基地入驻） -->
      <div class="card grid8">
        <div v-for="g in coreGrids" :key="g.t" class="g8-item" @click="go(g.to)">
          <van-badge :content="g.badge || ''" max="99">
            <div class="g8-ic" :class="g.cls"><van-icon :name="g.i" /></div>
          </van-badge>
          <span>{{ g.t }}</span>
        </div>
      </div>

      <!-- 借鉴截图3：「我的掼蛋生涯」模块 -->
      <div class="career-wrap">
        <div class="career-tab">我的掼蛋生涯</div>
        <van-cell-group class="career-list" :border="false">
          <van-cell icon="award-o" title="个人联赛" value="已报名赛事 · 课程" is-link :to="authTo('/mine/events')" />
          <van-cell icon="chart-trending-o" title="成长档案与年度战报" value="曲线 · 荣誉证书" is-link :to="authTo('/mine/growth')" />
          <van-cell icon="medal-o" title="段位积分与排行榜" :value="m ? `${m.points || 0} 分` : ''" is-link :to="authTo('/mine/points')" />
          <van-cell icon="shield-o" title="约局信用分" is-link :to="authTo('/mine/credit')">
            <template #value>
              <span v-if="user.member" :style="{ color: credit >= 90 ? '#16a34a' : credit >= 80 ? '#d97706' : '#dc2626', fontWeight: 600 }">{{ credit }}</span>
            </template>
          </van-cell>
          <van-cell icon="calendar-o" title="我的牌桌与陪打预约" is-link :to="authTo('/mine/bookings')" />
        </van-cell-group>
      </div>

      <!-- 资产快览（保留钱包/优惠券/核销码/签到） -->
      <div class="card assets">
        <div @click="go(authTo('/mine/wallet'))"><b>¥{{ m ? Number(m.balance || 0) : 0 }}</b><span>余额</span></div>
        <div @click="go(authTo('/mine/coupons'))"><b>{{ user.couponCount || 0 }}</b><span>优惠券</span></div>
        <div @click="go(authTo('/mine/member'))"><b>{{ user.cardRemain >= 9000 ? '不限次' : (user.cardRemain || 0) }}</b><span>场馆卡</span></div>
        <div @click="go(authTo('/mine/code'))"><b style="color:#dc2626"><van-icon name="qr" /></b><span>核销码</span></div>
      </div>

      <!-- 角色工作台与更多服务（完整保留全部既有路由） -->
      <van-cell-group inset style="margin-top:12px">
        <van-cell icon="vip-card-o" title="五档平台会员 · 银票预付" is-link :to="authTo('/mine/vip')" :value="m?.vipPlanCode && m.vipPlanCode !== 'FREE' ? m.vipPlanCode : '0~1980元 · 最优折'" />
        <van-cell icon="idcard" title="实名认证与未成年人保护" is-link :to="authTo('/mine/real-auth')">
          <template #value>
            <van-tag v-if="m?.realAuthStatus === 1" type="success">已实名</van-tag>
            <van-tag v-else-if="m?.realAuthStatus === 2" type="warning">审核中</van-tag>
            <span v-else style="color:#c81e1e;font-weight:600">认证领{{ comp.rewardBeans || 100 }}豆</span>
          </template>
        </van-cell>
        <van-cell icon="records-o" title="电子发票申请" is-link :to="authTo('/mine/invoice')" value="个人 / 企业" />
        <van-cell icon="service-o" title="投诉举报与封号申诉" is-link :to="authTo('/mine/complaint')" value="24h响应 · 7日申诉" />
        <van-cell v-if="user.ownerBases?.length" icon="scan" title="基地核销（老板端）" is-link to="/mine/owner" :value="user.ownerBases[0].name" />
        <van-cell v-if="user.agent && comp.modules.promo" icon="share-o" title="代理工作台" is-link to="/mine/agent" :value="user.agent.city" />
        <van-cell v-if="comp.modules.im" icon="chat-o" title="私信 · 好友 · 群组" is-link :to="authTo('/chat')">
          <template #value>
            <van-badge v-if="(user.imUnread || 0) + (user.friendApplies || 0)" :content="(user.imUnread || 0) + (user.friendApplies || 0)" max="99" />
            <span v-else>私聊 · 建群</span>
          </template>
        </van-cell>
        <van-cell v-if="comp.modules.forum" icon="comment-o" title="掼蛋论坛（8 大专区）" is-link to="/forum" value="发帖 · 版主治理" />
        <van-cell icon="chat-o" title="掼蛋 AI 知识助手" is-link to="/ai" value="规则 · 判罚 · 算分" />
        <van-cell icon="notes-o" title="权威知识库与每日一题" is-link to="/kb" value="答题赚掼豆" />
        <van-cell icon="medal-o" title="关于山城约掼（平台简介）" is-link to="/about" value="沙坪坝区掼牌协会" />
        <van-cell icon="gold-coin-o" title="每日签到与掼豆任务" is-link :to="authTo('/mine/tasks')" :value="`${m ? m.beans || 0 : 0} 豆`" />
        <van-cell v-if="comp.modules.shop" icon="bag-o" title="山城约掼周边商城" is-link to="/shop" value="牌具 · 门票 · 电子券" />
        <van-cell v-if="comp.modules.shop" icon="logistics" title="商城物流订单" is-link :to="authTo('/shop/orders')" />
        <van-cell v-if="comp.modules.shop" icon="shop-o" title="周边合作商家" is-link to="/mall" />
        <van-cell icon="records-o" title="记分本" is-link :to="authTo('/score')" />
        <van-cell v-if="comp.modules.promo" icon="fire-o" title="拼团与集赞活动" is-link to="/activity" />
        <van-cell icon="friends-o" title="我的牌友" is-link :to="authTo('/mine/friends')" />
        <van-cell v-if="comp.modules.coach" icon="service-o" title="陪打预约与工作台" is-link :to="authTo('/mine/coach-bookings')" />
        <van-cell icon="certificate" title="认证讲师与裁判" is-link to="/instructors" />
        <van-cell icon="location-o" title="合作基地" is-link to="/bases" />
        <van-cell icon="shield-o" title="退款规则与隐私保护" is-link to="/mine/compliance" value="预收款公示" />
        <van-cell icon="add-square" title="入驻与合作中心" label="代理 · 基地 · 俱乐部 · 商家 · 陪打" is-link :to="authTo('/mine/join')" />
      </van-cell-group>
      <p class="footnote" style="text-align:center;margin:18px 0" @click="go('/about')">重庆市沙坪坝区掼牌运动协会 · 山城约掼俱乐部 ›</p>
    </van-pull-refresh>
    <TabBar />
  </div>
</template>

<script setup>
defineOptions({ name: 'Mine' })
import { computed, onActivated, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { useComplianceStore } from '@/store/compliance'
import { RANKS, RANK_COLORS } from '@/utils'
import TabBar from '@/components/TabBar.vue'

const router = useRouter(), user = useUserStore(), comp = useComplianceStore()
comp.load()
const m = computed(() => user.member)
const credit = computed(() => user.member?.creditScore ?? 100)
const refreshing = ref(false)
const maskPhone = p => (p ? p.replace(/(\d{3})\d{4}(\d{4})/, '$1****$2') : '')
const authTo = p => (user.member ? p : '/login')
const go = to => router.push(to)

// 成长值与星级计算（每 500 成长值升 1 级）
const totalExp = computed(() => {
  if (!m.value) return 0
  return Math.max(0, Number(m.value.points || 0) + Number(m.value.matchCount || 0) * 15)
})
const vipLv = computed(() => Math.min(9, Math.floor(totalExp.value / 500)))
const nextExp = computed(() => (vipLv.value + 1) * 500)
const curExp = computed(() => totalExp.value)
const expPct = computed(() => Math.min(100, Math.max(4, Math.round(((totalExp.value % 500) / 500) * 100))))
const vipStars = computed(() => (m.value ? Math.min(5, Math.max(1, vipLv.value + (user.cardRemain > 0 ? 1 : 0))) : 0))

const coreGrids = computed(() => [
  { t: '订单', i: 'orders-o', to: authTo('/mine/merchant-orders'), cls: 'c-blue' },
  { t: '裁判', i: 'friends', to: authTo('/mine/referee'), cls: 'c-red', badge: user.refereeCount > 0 ? user.refereeCount : '' },
  { t: '俱乐部', i: 'medal', to: '/orgs', cls: 'c-indigo' },
  { t: '约掼蛋', i: 'guide-o', to: authTo('/match/my'), cls: 'c-sky' },
  { t: '加入协会', i: 'bag', to: authTo('/mine/org-apply'), cls: 'c-cyan' },
  { t: '地址簿', i: 'edit', to: authTo('/shop/address'), cls: 'c-blue' },
  { t: '商家入驻', i: 'shop', to: authTo('/mine/merchant'), cls: 'c-amber' },
  { t: '基地入驻', i: 'chat', to: authTo('/mine/apply'), cls: 'c-teal' }
])

async function refresh() { try { await user.load() } finally { refreshing.value = false } }
onMounted(refresh)
onActivated(refresh)
</script>

<style scoped>
.mine-page { position: relative; }
.top-bg {
  position: absolute; top: 0; left: 0; right: 0; height: 220px; pointer-events: none; z-index: 0;
  background: radial-gradient(circle at 85% 0%, #dbeafe 0%, #eef6ff 45%, transparent 80%);
}
:global(html.dark) .top-bg { background: radial-gradient(circle at 85% 0%, rgba(59, 130, 246, .18) 0%, transparent 72%); }
.me-hd {
  position: relative; z-index: 1; display: flex; align-items: center; justify-content: space-between;
  padding: calc(16px + env(safe-area-inset-top)) 16px 14px;
}
.me-left { display: flex; align-items: center; gap: 12px; min-width: 0; flex: 1; }
.av {
  width: 60px; height: 60px; border-radius: 50%; color: #fff; font-size: 24px; font-weight: 700;
  display: flex; align-items: center; justify-content: center; overflow: hidden; flex-shrink: 0;
  border: 2.5px solid #fff; box-shadow: 0 4px 12px rgba(15, 23, 42, .1);
}
.av img { width: 100%; height: 100%; object-fit: cover; }
.who { min-width: 0; }
.nm { font-size: 20px; font-weight: 800; color: var(--ios-text); }
.ph { font-size: 13px; color: var(--ios-text-2); margin-top: 3px; display: flex; align-items: center; gap: 4px; }
.hd-ops { display: flex; align-items: center; gap: 14px; }
:global(html.dark) .hd-ops .van-icon { color: #e2e8f0 !important; }

/* 借鉴截图3：五星蓝紫会员成长卡 */
.vip-card {
  position: relative; z-index: 1; margin: 0 14px 10px; border-radius: 16px; padding: 16px 16px 14px;
  color: #fff; overflow: hidden;
  background: linear-gradient(125deg, #34b3ff 0%, #4d9aff 50%, #7c8cff 100%);
  box-shadow: 0 10px 24px rgba(59, 130, 246, .28);
}
.vip-wm {
  position: absolute; right: 8px; bottom: -18px; font-size: 92px; font-weight: 900; font-style: italic;
  color: rgba(255, 255, 255, .13); letter-spacing: 2px; pointer-events: none; user-select: none;
}
.vip-stars { display: flex; align-items: center; gap: 4px; font-size: 20px; }
.st-on { color: #fde047; filter: drop-shadow(0 1px 4px rgba(250, 204, 21, .6)); }
.st-off { color: rgba(255, 255, 255, .42); }
.vip-title { font-size: 22px; font-weight: 800; margin-left: 6px; letter-spacing: 1px; }
.vip-chip {
  margin-left: auto; font-size: 11.5px; font-weight: 600; padding: 3px 10px; border-radius: 999px;
  background: rgba(255, 255, 255, .24); backdrop-filter: blur(6px);
}
.vip-lv-row { display: flex; justify-content: space-between; font-size: 12px; opacity: .92; margin-top: 10px; max-width: 68%; }
.vip-bar { height: 5px; border-radius: 99px; background: rgba(255, 255, 255, .32); overflow: hidden; margin: 4px 0; max-width: 68%; }
.vip-bar i { display: block; height: 100%; border-radius: 99px; background: linear-gradient(90deg, #fef08a, #fff); }
.vip-exp { font-size: 11.5px; opacity: .9; }
.vip-metrics {
  position: relative; display: grid; grid-template-columns: repeat(3, 1fr); margin-top: 14px;
  text-align: center;
}
.vip-metrics > div { display: flex; flex-direction: column; gap: 3px; position: relative; }
.vip-metrics > div + div::before {
  content: ''; position: absolute; left: 0; top: 18%; bottom: 18%; width: 1px; background: rgba(255, 255, 255, .36);
}
.vip-metrics span { font-size: 12.5px; opacity: .92; }
.vip-metrics b { font-size: 14.5px; font-weight: 700; font-variant-numeric: tabular-nums; }

/* 借鉴截图3：邀请好友领掼豆横幅 */
.invite-banner {
  position: relative; z-index: 1; margin: 0 14px 12px; padding: 10px 14px; border-radius: 12px;
  background: repeating-linear-gradient(90deg, #fffbe6 0 14px, #fef9d7 14px 15px);
  border: 1px solid #fde68a; display: flex; align-items: center; justify-content: space-between; gap: 8px;
}
.ib-text { font-size: 15px; font-weight: 800; color: #1f2937; letter-spacing: .2px; }
.ib-text b { color: #dc2626; }
.ib-btn {
  flex-shrink: 0; padding: 5px 14px; border-radius: 999px; font-size: 12.5px; font-weight: 700;
  color: #5c3d00; background: linear-gradient(135deg, #fde047, #f59e0b);
  box-shadow: 0 3px 8px rgba(245, 158, 11, .28);
}

/* 8 宫格高频入口 */
.grid8 {
  display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px 4px;
  padding: 16px 8px 14px; margin: 0 14px 12px; border-radius: 16px;
}
.g8-item { display: flex; flex-direction: column; align-items: center; gap: 6px; font-size: 12.5px; font-weight: 500; color: var(--ios-text); cursor: pointer; }
.g8-ic {
  width: 44px; height: 44px; border-radius: 14px; font-size: 22px; color: #fff;
  display: flex; align-items: center; justify-content: center;
  box-shadow: 0 4px 10px rgba(37, 99, 235, .16);
}
.c-blue { background: linear-gradient(135deg, #60a5fa, #2563eb); }
.c-red { background: linear-gradient(135deg, #f87171, #c81e1e); box-shadow: 0 4px 10px rgba(200, 30, 30, .24); }
.c-indigo { background: linear-gradient(135deg, #818cf8, #4f46e5); }
.c-sky { background: linear-gradient(135deg, #38bdf8, #0284c7); }
.c-cyan { background: linear-gradient(135deg, #22d3ee, #0891b2); }
.c-amber { background: linear-gradient(135deg, #fbbf24, #d97706); }
.c-teal { background: linear-gradient(135deg, #34d399, #059669); }

/* 借鉴截图3：我的掼蛋生涯 */
.career-wrap { margin: 0 14px 12px; }
.career-tab {
  display: inline-block; background: var(--ios-card); padding: 9px 18px 6px;
  border-radius: 14px 14px 0 0; font-size: 15px; font-weight: 800; color: var(--ios-text);
  box-shadow: 0 -2px 8px rgba(15, 23, 42, .03);
}
.career-list { border-radius: 0 14px 14px 14px; overflow: hidden; box-shadow: 0 2px 10px rgba(15, 23, 42, .04); }

.assets { display: grid; grid-template-columns: repeat(4, 1fr); padding: 12px 0; margin: 0 14px; border-radius: 14px; }
.assets > div { display: flex; flex-direction: column; align-items: center; gap: 2px; cursor: pointer; }
.assets > div + div { border-left: .5px solid var(--ios-sep); }
.assets b { font-size: 16px; font-weight: 700; font-variant-numeric: tabular-nums; }
.assets span { font-size: 11px; color: var(--ios-text-2); }
</style>
