<template>
  <div class="h5-container">
    <van-nav-bar title="我的段位与积分" left-arrow @click-left="router.back()" />

    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <div style="padding: 12px 14px 30px">
        <div class="dan-hero">
          <div style="font-size: 12px; opacity: 0.85">官方认证竞技段位</div>
          <div class="dan-big">{{ auth.user?.danName || '业余一段' }}</div>
          <div style="font-size: 13px; margin-top: 6px">累计竞技积分：<b>{{ auth.user?.totalPoints || 100 }} 分</b></div>
        </div>

        <div class="ios-section-title"><span>竞技积分变动流水</span></div>

        <van-list v-model:loading="loading" :finished="finished" finished-text="— 已加载全部积分记录 —" @load="loadNextPage">
          <div class="ios-card" style="padding: 6px 14px">
            <div v-for="s in list" :key="s.id" class="score-row">
              <div>
                <b style="font-size: 13.5px">{{ s.tournamentTitle }}</b>
                <div style="font-size: 11.5px; color: var(--ios-secondary); margin-top: 2px">
                  {{ s.beforeDan }} → {{ s.afterDan }} · {{ String(s.createTime || '').replace('T', ' ').slice(0, 16) }}
                </div>
              </div>
              <b class="delta" :class="{ neg: s.changePoints < 0 }">
                {{ s.changePoints >= 0 ? '+' : '' }}{{ s.changePoints }}
              </b>
            </div>
            <div v-if="!loading && list.length === 0" style="text-align: center; padding: 20px; color: var(--ios-muted)">暂无积分变动记录</div>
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
import { useH5AuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useH5AuthStore()
const list = ref<any[]>([])
const pageNum = ref(1)
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)

async function loadNextPage() {
  try {
    const res: any = await request.get('/h5/my/scores', { params: { pageNum: pageNum.value, pageSize: 10 } })
    const rows = res.data?.records || []
    if (pageNum.value === 1) list.value = rows
    else list.value.push(...rows)
    pageNum.value++
    if (list.value.length >= (res.data?.total || 0) || rows.length === 0) finished.value = true
  } finally {
    loading.value = false
    refreshing.value = false
  }
}
function onRefresh() { pageNum.value = 1; finished.value = false; loading.value = true; loadNextPage() }
</script>

<style scoped>
.dan-hero {
  border-radius: 20px; padding: 22px 18px; color: #fff; text-align: center;
  background: linear-gradient(135deg, #0a2540, #1d4ed8 60%, #c99738);
}
.dan-big { font-size: 28px; font-weight: 900; margin-top: 6px; letter-spacing: 1px; }
.score-row {
  display: flex; justify-content: space-between; align-items: center;
  padding: 11px 0; border-bottom: 0.5px solid var(--ios-separator);
}
.score-row:last-child { border-bottom: none; }
.delta { font-size: 16px; color: var(--ios-green); }
.delta.neg { color: var(--ios-red); }
</style>
