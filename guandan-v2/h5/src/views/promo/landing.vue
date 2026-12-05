<template>
  <div class="page no-tab landing">
    <van-loading size="30" vertical color="var(--ios-red)">正在为您跳转...</van-loading>
  </div>
</template>
<script setup>
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { post } from '@/api/request'
import { savePromoAttr, visitorKey } from '@/utils/promo'

const route = useRoute(), router = useRouter()

onMounted(async () => {
  const code = String(route.query.c || route.query.invite || '').trim().toUpperCase()
  const ch = String(route.query.ch || '').trim().toUpperCase()
  const target = String(route.query.t || '').trim()
  const scene = String(route.query.s || 'home').trim()
  const targetId = route.query.id ? Number(route.query.id) : undefined

  if (code || ch) {
    savePromoAttr(code, ch, 7)
    try {
      await post('/app/promo/visit', {
        promoCode: code || undefined,
        channelCode: ch || undefined,
        visitorKey: visitorKey(),
        eventType: 'open',
        scene,
        targetId
      }, { silent: true })
    } catch { /* ignore */ }
  }

  if (target && target.startsWith('/')) {
    return router.replace(target)
  }
  if (scene === 'event' && targetId) return router.replace('/event/' + targetId)
  if (scene === 'base' && targetId) return router.replace('/base/' + targetId)
  if (scene === 'activity' && targetId) return router.replace('/activity/' + targetId)
  if (scene === 'shop') return router.replace('/shop')
  router.replace({ path: '/login', query: { ...(code ? { invite: code } : {}), ...(ch ? { ch } : {}) } })
})
</script>
<style scoped>
.landing { min-height: 100vh; display: flex; align-items: center; justify-content: center; }
</style>
