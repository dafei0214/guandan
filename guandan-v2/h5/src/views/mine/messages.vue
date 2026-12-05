<template>
  <div class="page no-tab">
    <NavBar><template #right><span class="nav-act" @click="readAll">全部已读</span></template></NavBar>
    <div style="height:10px" />
    <van-pull-refresh v-model="state.refreshing" @refresh="onRefresh">
      <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="没有更多了" @load="onLoad">
        <div v-for="m in list" :key="m.id" class="card card-pad msg" @click="open(m)">
          <div class="ic" :style="{ background: ICON[m.msgType]?.[1] }"><van-icon :name="ICON[m.msgType]?.[0] || 'bell'" /></div>
          <div class="main">
            <div class="r1"><b class="ellipsis">{{ m.title }}</b><span class="footnote">{{ friendly(m.createTime) }}</span></div>
            <div class="caption content">{{ m.content }}</div>
            <div v-if="m.wxStatus === 3" class="footnote">已同步推送微信订阅消息</div>
          </div>
          <span v-if="m.readFlag === 0" class="dot" />
        </div>
        <van-empty v-if="state.finished && !list.length" description="暂无消息" />
      </van-list>
    </van-pull-refresh>
  </div>
</template>
<script setup>
import dayjs from 'dayjs'
import { useRouter } from 'vue-router'
import { post } from '@/api/request'
import { useList } from '@/utils/useList'
import { useUserStore } from '@/store/user'
import NavBar from '@/components/NavBar.vue'
const router = useRouter(), user = useUserStore()
const ICON = { 1: ['friends', '#ff3b30'], 2: ['passed', '#ff9500'], 3: ['bell', '#8e8e93'], 4: ['flag-o', '#34c759'], 5: ['coupon', '#af52de'], 6: ['scan', '#007aff'], 7: ['like-o', '#ff2d55'], 8: ['fire-o', '#ff6b2c'] }
const { list, state, onLoad, onRefresh } = useList('/app/mine/messages', () => ({}), 15)
const friendly = t => { const d = dayjs(t); return d.isSame(dayjs(), 'day') ? d.format('HH:mm') : d.format('M月D日') }
async function open(m) {
  if (m.readFlag === 0) { post('/app/mine/messages/read', null, { params: { id: m.id } }); m.readFlag = 1; user.unread = Math.max(0, user.unread - 1) }
  if (m.msgType === 1 && m.bizId) router.push('/match/' + m.bizId)
  else if (m.msgType === 4 && m.bizId) router.push('/event/' + m.bizId)
  else if (m.msgType === 7 && m.bizId) router.push('/member/' + m.bizId)
  else if (m.msgType === 8 && (m.title.includes('集赞') || m.title.includes('点赞')) && m.bizId) router.push('/like/' + m.bizId)
  else if (m.title.includes('陪打')) router.push(m.title.includes('新的陪打预约') || m.msgType === 2 || (m.title.includes('取消') && m.content?.includes('被牌友取消')) ? '/mine/coach' : '/mine/coach-bookings')
  else if ((m.msgType === 2 && m.title.includes('商')) || m.title.includes('结算')) router.push('/mine/merchant')
  else if (m.title.includes('台费')) router.push('/mine/bookings')
  else if (m.title.includes('充值')) router.push('/mine/wallet')
  else if (m.title.includes('商城订单') && m.bizId) router.push('/shop/order/' + m.bizId)
  else if (m.title.includes('代理') || m.title.includes('推广')) router.push('/mine/invite')
  else if (m.title.includes('购买成功') || m.title.includes('商品订单') || m.title.includes('商品已核销')) router.push('/mine/merchant-orders')
  else if (m.msgType === 8) router.push(m.title.includes('拼团') && m.bizId ? '/group/' + m.bizId : '/activity')
  else if (m.msgType === 3 && m.title.includes('会员卡')) router.push('/mine/member')
  else if (m.msgType === 5) router.push('/mine/coupons')
  else if (m.msgType === 2) router.push('/mine/apply')
}
async function readAll() { await post('/app/mine/messages/read'); list.value.forEach(m => (m.readFlag = 1)); user.unread = 0 }
</script>
<style scoped>
.nav-act { color: var(--ios-red); font-size: 15px; }
.msg { display: flex; gap: 12px; align-items: flex-start; position: relative; }
.ic { width: 38px; height: 38px; border-radius: 10px; color: #fff; font-size: 20px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.main { flex: 1; min-width: 0; }
.r1 { display: flex; justify-content: space-between; gap: 8px; margin-bottom: 3px; }
.content { line-height: 1.5; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
.dot { position: absolute; top: 12px; right: 10px; width: 8px; height: 8px; border-radius: 50%; background: var(--ios-red); }
</style>
