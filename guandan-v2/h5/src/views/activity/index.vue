<template>
  <div class="page no-tab">
    <NavBar><template #right><span v-if="logged" class="nav-act" @click="$router.push('/activity/my')">我的拼团</span></template></NavBar>
    <van-pull-refresh v-model="refreshing" @refresh="load">
      <div style="height:12px" />
      <div v-for="a in list" :key="a.id" class="card act" @click="$router.push('/activity/' + a.id)">
        <div class="top" :class="'t' + a.activityType">
          <span class="tag">{{ a.activityType === 1 ? a.groupSize + '人拼团' : a.activityType === 3 ? '集 ' + a.likeTarget + ' 赞解锁' : '限时领券' }}</span>
          <div class="nm">{{ a.name }}</div>
          <div v-if="a.activityType === 1" class="price"><small>¥</small>{{ Number(a.groupPrice) }}<del>¥{{ Number(a.originPrice) }}</del></div>
          <div v-else class="price">{{ a.couponName }}</div>
        </div>
        <div class="bt">
          <span class="footnote">{{ a.phase === 0 ? fmt(a.startTime, 'M月D日 HH:mm') + ' 开始' : '截止 ' + fmt(a.endTime, 'M月D日 HH:mm') }}
            <template v-if="a.activityType === 1"> · 已有 {{ a.joinedCount || 0 }} 人拼成</template>
            <template v-else-if="a.remainStock != null"> · 剩余 {{ a.remainStock }} 张</template></span>
          <van-button size="mini" round type="primary" :disabled="a.phase !== 1 || (a.activityType !== 1 && a.myClaimed >= a.perLimit)">{{ btn(a) }}</van-button>
        </div>
      </div>
      <van-empty v-if="loaded && !list.length" description="暂无进行中的活动" />
      <p class="footnote" style="text-align:center;margin:12px 32px">会员卡与优惠券仅限合作基地场地使用，不可提现、转赠。</p>
    </van-pull-refresh>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { get } from '@/api/request'
import { fmt } from '@/utils'
import { getToken } from '@/utils/auth'
import NavBar from '@/components/NavBar.vue'
const list = ref([]), refreshing = ref(false), loaded = ref(false), logged = !!getToken()
const btn = a => (a.phase === 0 ? '未开始' : a.phase === 2 ? '已结束' : a.activityType === 1 ? '去拼团' : a.activityType === 3 ? (a.myClaimed >= a.perLimit ? '已发起' : '去集赞') : a.myClaimed >= a.perLimit ? '已领取' : '立即领')
async function load() { try { list.value = (await get('/app/activity/list')).data } finally { refreshing.value = false; loaded.value = true } }
onMounted(load)
</script>
<style scoped>
.nav-act { color: var(--ios-red); font-size: 15px; }
.top { padding: 16px; color: #fff; position: relative; overflow: hidden; }
.top.t1 { background: linear-gradient(120deg, #ff3b30, #ff6b5e); } .top.t2 { background: linear-gradient(120deg, #af52de, #ff2d55); }
.top::after { content: ''; position: absolute; right: -30px; top: -30px; width: 120px; height: 120px; border-radius: 50%; background: rgba(255,255,255,.12); }
.tag { display: inline-block; font-size: 12px; padding: 2px 8px; border-radius: 10px; background: rgba(255,255,255,.25); }
.nm { font-size: 18px; font-weight: 700; margin: 6px 0 2px; }
.price { font-size: 30px; font-weight: 700; } .price small { font-size: 16px; } .price del { font-size: 14px; font-weight: 400; opacity: .75; margin-left: 8px; }
.top.t3 { background: linear-gradient(120deg, #ff9500, #ff2d55); }
.top.t2 .price, .top.t3 .price { font-size: 16px; font-weight: 500; opacity: .95; }
.bt { display: flex; justify-content: space-between; align-items: center; padding: 10px 16px; gap: 10px; }
.bt .van-button { flex-shrink: 0; white-space: nowrap; padding: 0 12px; }
</style>
