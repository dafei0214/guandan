<template>
  <div class="page no-tab">
    <NavBar />
    <div class="segment" style="margin-top:10px">
      <div v-for="t in tabs" :key="t.v" :class="{ on: status === t.v }" @click="status = t.v; reset()">{{ t.n }}</div>
    </div>
    <van-pull-refresh v-model="state.refreshing" @refresh="onRefresh">
      <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="没有更多了" @load="onLoad">
        <div v-for="c in list" :key="c.id" class="cp" :class="{ off: status !== 0 }">
          <div class="l"><b>{{ c.freeTimes }}</b><span>次免费</span></div>
          <div class="m">
            <div class="t ellipsis">{{ c.couponName }}</div>
            <div class="footnote">{{ c.baseName ? '限 ' + c.baseName : '全部合作基地通用' }}</div>
            <div class="footnote">{{ status === 1 ? '使用于 ' + fmt(c.useTime) : '有效期至 ' + fmt(c.expireTime, 'YYYY-MM-DD') }}</div>
          </div>
          <div class="r">
            <span class="chip" :class="status === 0 ? 'red' : 'gray'">{{ dictLabel(dict, 'gd_coupon_source', c.source) }}</span>
            <van-button v-if="status === 0" size="mini" round type="primary" to="/mine/code">去使用</van-button>
          </div>
        </div>
        <van-empty v-if="state.finished && !list.length" description="暂无优惠券，邀请好友可得免费券" />
      </van-list>
    </van-pull-refresh>
  </div>
</template>
<script setup>
import { ref } from 'vue'
import { useList } from '@/utils/useList'
import { fmt, useDict, dictLabel } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const tabs = [{ n: '未使用', v: 0 }, { n: '已使用', v: 1 }, { n: '已过期', v: 2 }]
const status = ref(0)
const dict = useDict('gd_coupon_source')
const { list, state, onLoad, onRefresh, reset } = useList('/app/mine/coupons', () => ({ status: status.value }))
</script>
<style scoped>
.cp { display: flex; align-items: stretch; margin: 0 16px 12px; background: var(--ios-card); border-radius: 14px; overflow: hidden; }
.l { width: 92px; flex-shrink: 0; background: linear-gradient(135deg, #ff6b5e, #ff3b30); color: #fff; display: flex; flex-direction: column; align-items: center; justify-content: center; position: relative; }
.l::after { content: ''; position: absolute; right: -1px; top: 8px; bottom: 8px; border-right: 2px dashed var(--ios-card); }
.l b { font-size: 30px; line-height: 1.1; } .l span { font-size: 12px; }
.off .l { background: var(--ios-text-3); }
.m { flex: 1; min-width: 0; padding: 12px; } .m .t { font-weight: 600; margin-bottom: 4px; }
.r { display: flex; flex-direction: column; align-items: flex-end; justify-content: space-between; padding: 12px 12px 12px 0; gap: 6px; flex-shrink: 0; }
</style>
