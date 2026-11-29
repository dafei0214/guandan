<template>
  <div class="h5-container">
    <van-nav-bar title="邀请好友得免费券" left-arrow @click-left="router.back()" />

    <div style="padding: 14px 16px 32px">
      <!-- Apple 风格专属邀请海报卡片 -->
      <div class="poster-card">
        <div class="poster-pill">智弈掼蛋 · 好友裂变礼遇</div>
        <h2 class="poster-title">邀请牌友一起绿色竞技<br />双方立得基地免费体验券</h2>
        <p class="poster-sub">好友使用您的专属邀请码或链接注册后，您和好友账户将自动各到账 1 张全国合作基地免费体验券！</p>

        <div class="code-box">
          <div style="font-size: 11px; opacity: 0.78">我的专属邀请码</div>
          <div class="invite-code">{{ auth.user?.inviteCode || 'GDADMIN1' }}</div>
          <div style="font-size: 11px; opacity: 0.8">邀请人：{{ auth.user?.nickname }} ({{ auth.user?.danName }})</div>
        </div>

        <div class="poster-btns">
          <button class="p-btn-white" @click="copyInviteLink">复制专属邀请链接</button>
          <button class="p-btn-glass" @click="copyInviteCode">复制邀请码</button>
        </div>
      </div>

      <div class="ios-section-title">
        <span>我的邀请裂变战绩</span>
        <span class="ios-pill blue">成功 {{ invites.length }} 人</span>
      </div>

      <div class="ios-card" style="padding: 6px 14px">
        <div v-for="i in invites" :key="i.id" class="inv-row">
          <div>
            <b>{{ i.inviteeName }}</b>
            <div style="font-size: 11.5px; color: var(--ios-muted)">{{ String(i.createTime || '').replace('T', ' ').slice(0, 16) }}</div>
          </div>
          <span class="ios-pill green">双方已获免费券</span>
        </div>
        <div v-if="invites.length === 0" style="text-align: center; padding: 20px; color: var(--ios-muted)">
          暂未邀请好友，快分享您的专属邀请海报吧！
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showSuccessToast } from 'vant'
import request from '@/utils/request'
import { useH5AuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useH5AuthStore()
const invites = ref<any[]>([])

function copyInviteCode() {
  const code = auth.user?.inviteCode || ''
  navigator.clipboard?.writeText(code).catch(() => {})
  showSuccessToast(`邀请码 ${code} 已复制`)
}

function copyInviteLink() {
  const code = auth.user?.inviteCode || ''
  const link = `${location.origin}/login?inviteCode=${code}`
  navigator.clipboard?.writeText(link).catch(() => {})
  showSuccessToast('专属邀请注册链接已复制，发给好友注册双方立获免费券！')
}

onMounted(async () => {
  const res: any = await request.get('/h5/my/invites')
  invites.value = res.data || []
})
</script>

<style scoped>
.poster-card {
  border-radius: 24px; padding: 22px 18px; color: #fff; text-align: center;
  background: linear-gradient(145deg, #0a192f 0%, #1d4ed8 55%, #059669 100%);
  box-shadow: 0 16px 36px rgba(29, 78, 216, 0.25);
}
.poster-pill {
  display: inline-block; padding: 4px 12px; border-radius: 999px; font-size: 11.5px; font-weight: 700;
  background: rgba(255, 255, 255, 0.2); backdrop-filter: blur(8px);
}
.poster-title { font-size: 21px; line-height: 1.35; font-weight: 900; margin: 12px 0 8px; }
.poster-sub { font-size: 12px; opacity: 0.88; line-height: 1.6; }
.code-box {
  margin: 16px 0; padding: 14px; border-radius: 16px;
  background: rgba(255, 255, 255, 0.14); border: 0.5px solid rgba(255, 255, 255, 0.28);
}
.invite-code { font-size: 26px; font-weight: 900; letter-spacing: 3px; color: #fde68a; margin: 4px 0; }
.poster-btns { display: grid; grid-template-columns: 1.3fr 1fr; gap: 10px; }
.p-btn-white {
  border: none; background: #fff; color: #1d4ed8; border-radius: 12px; padding: 11px; font-size: 13.5px; font-weight: 700; cursor: pointer;
}
.p-btn-glass {
  border: 1px solid rgba(255, 255, 255, 0.45); background: rgba(255, 255, 255, 0.15); color: #fff;
  border-radius: 12px; padding: 11px; font-size: 13.5px; font-weight: 700; cursor: pointer;
}
.inv-row {
  display: flex; justify-content: space-between; align-items: center;
  padding: 11px 0; border-bottom: 0.5px solid var(--ios-separator);
}
.inv-row:last-child { border-bottom: none; }
</style>
