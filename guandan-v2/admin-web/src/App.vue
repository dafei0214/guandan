<template>
  <router-view />
</template>
<script setup>
import { useAppStore } from '@/store/app'
useAppStore().initTheme()
</script>
