<template>
  <van-nav-bar :title="title || $route.meta.title" left-arrow fixed placeholder safe-area-inset-top @click-left="back">
    <template #right><slot name="right" /></template>
  </van-nav-bar>
</template>
<script setup>
import { useRouter } from 'vue-router'
defineProps({ title: String })
const router = useRouter()
const back = () => (history.state?.back ? router.back() : router.replace('/home'))
</script>
