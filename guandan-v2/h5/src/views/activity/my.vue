<template>
  <div class="page no-tab">
    <NavBar />
    <div style="height:12px" />
    <div v-for="t in list" :key="t.id" class="card card-pad row" @click="$router.push('/group/' + t.id)">
      <div class="main">
        <b class="ellipsis">{{ t.activityName }}</b>
        <div class="footnote">团号 {{ t.teamNo }} · {{ t.joinedCount }}/{{ t.groupSize }} 人 · {{ fmt(t.createTime, 'M月D日 HH:mm') }}</div>
      </div>
      <span class="chip" :class="ST[t.status][1]">{{ ST[t.status][0] }}</span>
    </div>
    <van-empty v-if="loaded && !list.length" description="还没有参加过拼团" />
    <template v-if="likes.length">
      <div class="section-title">我的集赞</div>
      <div v-for="t in likes" :key="'l' + t.id" class="card card-pad row" @click="$router.push('/like/' + t.id)">
        <div class="main">
          <b class="ellipsis">{{ t.activityName }}</b>
          <div class="footnote">已获 {{ t.likedCount }}/{{ t.target }} 赞 · {{ fmt(t.createTime, 'M月D日 HH:mm') }}</div>
        </div>
        <span class="chip" :class="LS[t.status][1]">{{ LS[t.status][0] }}</span>
      </div>
    </template>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { get } from '@/api/request'
import { fmt } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const ST = { 0: ['拼团中', 'orange'], 1: ['已成团', 'green'], 2: ['未成团·已退款', 'gray'] }
const LS = { 0: ['集赞中', 'orange'], 1: ['已解锁', 'green'], 2: ['已过期', 'gray'] }
const list = ref([]), likes = ref([]), loaded = ref(false)
onMounted(async () => {
  const [a, b] = await Promise.all([get('/app/activity/my/teams'), get('/app/activity/my/likes')])
  list.value = a.data; likes.value = b.data; loaded.value = true
})
</script>
<style scoped>
.row { display: flex; align-items: center; gap: 10px; } .main { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 3px; }
.chip { flex-shrink: 0; }
</style>
