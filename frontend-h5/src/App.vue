<template>
  <van-config-provider :theme="theme.isDark ? 'dark' : 'light'">
    <router-view />
  </van-config-provider>
</template>

<script setup lang="ts">
import { useH5ThemeStore } from '@/stores/theme'
const theme = useH5ThemeStore()
</script>
