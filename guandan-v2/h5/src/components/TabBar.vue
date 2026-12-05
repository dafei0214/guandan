<template>
  <van-tabbar route fixed placeholder safe-area-inset-bottom :border="true">
    <van-tabbar-item to="/home" icon="wap-home-o">首页</van-tabbar-item>
    <van-tabbar-item to="/match" icon="friends-o">约搭子</van-tabbar-item>
    <van-tabbar-item v-if="comp.modules.forum" to="/forum" icon="comment-o" :badge="(comp.modules.im ? ((user.imUnread || 0) + (user.friendApplies || 0)) : 0) || ''">论坛</van-tabbar-item>
    <van-tabbar-item to="/event" icon="medal-o">赛事</van-tabbar-item>
    <van-tabbar-item to="/mine" icon="user-o" :badge="user.unread || ''">我的</van-tabbar-item>
  </van-tabbar>
</template>
<script setup>
import { onMounted } from 'vue'
import { useUserStore } from '@/store/user'
import { useComplianceStore } from '@/store/compliance'
const user = useUserStore()
const comp = useComplianceStore()
onMounted(() => comp.load())
</script>
