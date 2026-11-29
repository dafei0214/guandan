<template>
  <van-config-provider :theme="app.isDark ? 'dark' : 'light'" :theme-vars="themeVars" theme-vars-scope="global">
    <router-view v-slot="{ Component, route }">
      <keep-alive :include="['Home', 'Match', 'Event', 'Mine']">
        <component :is="Component" :key="route.meta.keepKey || route.fullPath" />
      </keep-alive>
    </router-view>
  </van-config-provider>
</template>
<script setup>
import { computed } from 'vue'
import { useAppStore } from '@/store/app'
const app = useAppStore()
app.initTheme()
const themeVars = computed(() => ({
  primaryColor: '#ff3b30',
  buttonRadius: '12px',
  cellGroupInsetRadius: '12px',
  tabbarItemActiveColor: '#ff3b30',
  navBarIconColor: app.isDark ? '#ff453a' : '#ff3b30',
  navBarTextColor: app.isDark ? '#ff453a' : '#ff3b30',
  tabsBottomBarColor: '#ff3b30'
}))
</script>
