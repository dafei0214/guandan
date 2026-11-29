<template>
  <div class="page no-tab">
    <NavBar />
    <div class="segment" style="margin-top:10px">
      <div :class="{ on: type === 'events' }" @click="sw('events')">我的赛事</div>
      <div :class="{ on: type === 'courses' }" @click="sw('courses')">我的课程</div>
    </div>
    <van-pull-refresh v-model="state.refreshing" @refresh="onRefresh">
      <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="没有更多了" @load="onLoad">
        <EventCard v-for="e in list" :key="type + e.id" :e="e" :course="type === 'courses'" />
        <van-empty v-if="state.finished && !list.length" :description="type === 'events' ? '还没有报名赛事' : '还没有报名课程'">
          <van-button round type="primary" size="small" to="/event">去看看</van-button>
        </van-empty>
      </van-list>
    </van-pull-refresh>
  </div>
</template>
<script setup>
import { ref } from 'vue'
import { useList } from '@/utils/useList'
import NavBar from '@/components/NavBar.vue'
import EventCard from '@/components/EventCard.vue'
const type = ref('events')
const { list, state, onLoad, onRefresh, reset } = useList(() => '/app/my/' + type.value)
const sw = t => { type.value = t; reset() }
</script>
