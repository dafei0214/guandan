<template>
  <div class="page no-tab">
    <NavBar />
    <div style="height:10px" />
    <RankingList />
    <p class="footnote" style="text-align:center;padding:0 24px">积分来自赛事成绩与平台活动，仅用于竞技排名与段位评定。</p>
  </div>
</template>
<script setup>
import NavBar from '@/components/NavBar.vue'
import RankingList from '@/components/RankingList.vue'
</script>
