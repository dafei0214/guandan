<template>
  <div class="h5-container">
    <van-nav-bar title="我的免费体验券" left-arrow @click-left="router.back()" />

    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <div style="padding: 12px 14px 30px">
        <div class="ios-segmented" style="grid-template-columns: repeat(3, 1fr); margin-bottom: 12px">
          <button class="ios-seg-btn" :class="{ active: status === 0 }" @click="switchStatus(0)">未使用</button>
          <button class="ios-seg-btn" :class="{ active: status === 1 }" @click="switchStatus(1)">已核销</button>
          <button class="ios-seg-btn" :class="{ active: status === 2 }" @click="switchStatus(2)">已过期</button>
        </div>

        <van-list v-model:loading="loading" :finished="finished" finished-text="— 已加载全部优惠券 —" @load="loadNextPage">
          <div style="display: flex; flex-direction: column; gap: 10px">
            <div v-for="c in coupons" :key="c.id" class="ios-card coupon-card" :class="{ used: c.status !== 0 }">
              <div class="cp-left">
                <div class="cp-free">免费</div>
                <div style="font-size: 10.5px; opacity: 0.85">基地体验1次</div>
              </div>
              <div class="cp-right">
                <b>{{ c.couponName }}</b>
                <div class="cp-meta">适用：{{ c.applicableBase }}</div>
                <div class="cp-meta">券码：{{ c.couponCode }}</div>
                <div class="cp-meta">有效至：{{ String(c.expireTime || '').replace('T', ' ').slice(0, 16) }}</div>
              </div>
            </div>
          </div>
        </van-list>
      </div>
    </van-pull-refresh>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/utils/request'

const router = useRouter()
const status = ref(0)
const coupons = ref<any[]>([])
const pageNum = ref(1)
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)

async function loadNextPage() {
  try {
    const res: any = await request.get('/h5/my/coupons', { params: { pageNum: pageNum.value, pageSize: 10, status: status.value } })
    const rows = res.data?.records || []
    if (pageNum.value === 1) coupons.value = rows
    else coupons.value.push(...rows)
    pageNum.value++
    if (coupons.value.length >= (res.data?.total || 0) || rows.length === 0) finished.value = true
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

function onRefresh() { pageNum.value = 1; finished.value = false; loading.value = true; loadNextPage() }
function switchStatus(s: number) { status.value = s; coupons.value = []; onRefresh() }
</script>

<style scoped>
.coupon-card { display: flex; padding: 0; overflow: hidden; }
.coupon-card.used { opacity: 0.55; }
.cp-left {
  width: 92px; background: linear-gradient(135deg, #007aff, #34c759); color: #fff;
  display: flex; flex-direction: column; align-items: center; justify-content: center; flex-shrink: 0;
}
.cp-free { font-size: 20px; font-weight: 900; }
.cp-right { flex: 1; padding: 12px 14px; }
.cp-meta { font-size: 11.5px; color: var(--ios-secondary); margin-top: 3px; }
</style>
