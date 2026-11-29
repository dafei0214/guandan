<template>
  <div class="page no-tab">
    <NavBar />
    <div class="segment" style="margin-top:10px">
      <div :class="{ on: type === 'joined' }" @click="sw('joined')">我参与的</div>
      <div :class="{ on: type === 'created' }" @click="sw('created')">我发起的</div>
    </div>
    <van-pull-refresh v-model="state.refreshing" @refresh="onRefresh">
      <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="没有更多了" @load="onLoad">
        <MatchCard v-for="m in list" :key="m.id" :m="m" />
        <van-empty v-if="state.finished && !list.length" description="还没有约局记录" />
      </van-list>
    </van-pull-refresh>
  </div>
</template>
<script setup>
import { ref } from 'vue'
import { useList } from '@/utils/useList'
import NavBar from '@/components/NavBar.vue'
import MatchCard from '@/components/MatchCard.vue'
const type = ref('joined')
const { list, state, onLoad, onRefresh, reset } = useList('/app/match/my', () => ({ type: type.value }))
const sw = t => { type.value = t; reset() }
</script>
