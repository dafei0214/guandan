<template>
  <div class="h5-container">
    <router-view />

    <!-- Apple 风格毛玻璃 4 大底部导航栏：首页、约搭子、赛事、我的 -->
    <nav class="ios-tabbar">
      <div
        v-for="t in tabs"
        :key="t.path"
        class="ios-tab-item"
        :class="{ active: route.path === t.path }"
        @click="router.push(t.path)"
      >
        <van-icon :name="route.path === t.path ? t.activeIcon : t.icon" size="22" />
        <span>{{ t.label }}</span>
      </div>
    </nav>
  </div>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

const tabs = [
  { path: '/home', label: '首页', icon: 'wap-home-o', activeIcon: 'wap-home' },
  { path: '/matches', label: '约搭子', icon: 'friends-o', activeIcon: 'friends' },
  { path: '/events', label: '赛事', icon: 'medal-o', activeIcon: 'medal' },
  { path: '/mine', label: '我的', icon: 'user-o', activeIcon: 'user' }
]
</script>

<style scoped>
.ios-tabbar {
  position: fixed;
  left: 50%;
  transform: translateX(-50%);
  bottom: 0;
  width: 100%;
  max-width: 480px;
  height: calc(58px + env(safe-area-inset-bottom, 0px));
  padding-bottom: env(safe-area-inset-bottom, 0px);
  background: var(--ios-glass);
  backdrop-filter: saturate(180%) blur(24px);
  -webkit-backdrop-filter: saturate(180%) blur(24px);
  border-top: 0.5px solid var(--ios-separator);
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  z-index: 80;
}
.ios-tab-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  font-size: 10.5px;
  font-weight: 500;
  color: var(--ios-muted);
  cursor: pointer;
  transition: color 0.15s;
}
.ios-tab-item.active {
  color: var(--ios-blue);
  font-weight: 700;
}
</style>
