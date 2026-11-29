<template>
  <div class="page no-tab">
    <NavBar />
    <form action="/" @submit.prevent="reset">
      <van-search v-model="keyword" shape="round" placeholder="搜索基地名称或地址" @search="reset" @clear="reset" />
    </form>
    <van-pull-refresh v-model="state.refreshing" @refresh="onRefresh">
      <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="没有更多了" @load="onLoad">
        <div v-for="b in list" :key="b.id" class="card bc" @click="$router.push('/base/' + b.id)">
          <img :src="b.cover" />
          <div class="card-pad">
            <div class="t"><span class="ellipsis">{{ b.name }}</span><span v-if="b.recommend === 1" class="chip red">推荐</span></div>
            <div class="caption ellipsis"><van-icon name="location-o" /> {{ b.address }}</div>
            <div class="footnote">{{ b.businessHours }} · {{ b.tableCount }} 张牌桌<span v-if="b.distance != null"> · 距您 {{ b.distance }}km</span></div>
          </div>
        </div>
        <van-empty v-if="state.finished && !list.length" description="没有找到基地" />
      </van-list>
    </van-pull-refresh>
  </div>
</template>
<script setup>
import { ref } from 'vue'
import { useList } from '@/utils/useList'
import { getLocation } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const keyword = ref('')
let loc = null
getLocation().then(l => { loc = l })
const { list, state, onLoad, onRefresh, reset } = useList('/app/bases', () => ({ keyword: keyword.value || undefined, ...(loc || {}) }))
</script>
<style scoped>
.van-search { background: transparent; padding: 8px 8px 12px; }
.bc img { width: 100%; aspect-ratio: 16 / 7; object-fit: cover; display: block; }
.t { display: flex; align-items: center; gap: 8px; font-size: 17px; font-weight: 600; margin-bottom: 4px; }
</style>
