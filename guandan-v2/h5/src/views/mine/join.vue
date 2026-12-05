<template>
  <div class="page no-tab">
    <NavBar title="入驻与合作中心" />
    <div class="hero">
      <div class="ht">成为智弈掼蛋生态合伙人</div>
      <div class="hs">零入门费，统一审核、独立角色工作台，助力本地棋牌馆、俱乐部、商家、陪打师与区域推广共赢。</div>
    </div>

    <div class="list">
      <div v-for="it in items" :key="it.to" class="card card-pad item" @click="$router.push(it.to)">
        <div class="ic" :style="{ background: it.bg }"><van-icon :name="it.icon" /></div>
        <div class="main">
          <div class="r1"><b>{{ it.title }}</b><span class="chip" :class="it.tagCls">{{ it.tag }}</span></div>
          <div class="caption">{{ it.desc }}</div>
        </div>
        <van-icon name="arrow" color="var(--ios-text-3)" />
      </div>
    </div>
    <p class="footnote" style="text-align:center;margin:16px 24px">所有入驻申请均在 1-3 个工作日内完成审核，审核结果通过站内消息实时通知</p>
  </div>
</template>
<script setup>
import { computed } from 'vue'
import { useUserStore } from '@/store/user'
import NavBar from '@/components/NavBar.vue'

const user = useUserStore()
const items = computed(() => [
  {
    title: user.agent ? '代理工作台（已开通）' : '城市 / 区县推广代理',
    desc: user.agent ? `${user.agent.city} · 管理推广渠道、区域会员与二级代理` : '零入门费，两级封顶；按真实注册与消费获掼豆奖励',
    icon: 'share-o', bg: 'linear-gradient(135deg,#c8102e,#ff453a)',
    tag: user.agent ? '已开通' : '热门', tagCls: user.agent ? 'green' : 'red',
    to: user.agent ? '/mine/agent' : '/mine/agent-apply'
  },
  {
    title: user.ownerBases?.length ? '基地核销工作台' : '合作基地入驻',
    desc: user.ownerBases?.length ? `${user.ownerBases[0].name} · 扫码核销会员卡与台费结算` : '棋牌馆、茶社、赛事场地入驻，支持牌桌预约与到店核销',
    icon: 'location-o', bg: 'linear-gradient(135deg,#007aff,#5856d6)',
    tag: user.ownerBases?.length ? '老板端' : '场地', tagCls: 'blue',
    to: user.ownerBases?.length ? '/mine/owner' : '/mine/apply'
  },
  {
    title: '俱乐部 / 连锁门店入驻',
    desc: '创建专属竞技俱乐部或品牌连锁组织，管理成员与战队赛',
    icon: 'cluster-o', bg: 'linear-gradient(135deg,#30b0c7,#007aff)',
    tag: '组织', tagCls: 'blue',
    to: '/mine/org-apply'
  },
  {
    title: '周边商家工作台 / 入驻',
    desc: '茶饮、餐饮、牌具商家上架引流套餐，到店扫码核销、按月结算',
    icon: 'shop-collect-o', bg: 'linear-gradient(135deg,#ff9500,#ff5e3a)',
    tag: '商家', tagCls: 'orange',
    to: '/mine/merchant'
  },
  {
    title: '掼蛋陪打师工作台 / 入驻',
    desc: '认证高段位牌手接单陪练，自主配置可约时段与服务区域',
    icon: 'service-o', bg: 'linear-gradient(135deg,#af52de,#5856d6)',
    tag: '陪打', tagCls: 'orange',
    to: '/mine/coach'
  }
])
</script>
<style scoped>
.hero { margin: 12px 16px; border-radius: 18px; padding: 18px; color: #fff; background: linear-gradient(135deg,#1c1c1e,#3a3a3c); }
.ht { font-size: 19px; font-weight: 700; color: #f5d9a8; margin-bottom: 6px; }
.hs { font-size: 13px; opacity: .88; line-height: 1.55; }
.list { display: flex; flex-direction: column; }
.item { display: flex; align-items: center; gap: 12px; }
.ic { width: 46px; height: 46px; border-radius: 13px; color: #fff; font-size: 24px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.main { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; }
.r1 { display: flex; align-items: center; gap: 6px; font-size: 15px; }
</style>
