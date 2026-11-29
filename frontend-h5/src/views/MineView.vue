<template>
  <div class="ios-page">
    <header class="ios-navbar">
      <div class="ios-large-title">我的</div>
      <span class="ios-pill green" v-if="auth.loggedIn">{{ profile.user?.danName || auth.user?.danName }}</span>
    </header>

    <div class="page-pad">
      <!-- 个人头部卡片 -->
      <div class="ios-card profile-hero" @click="!auth.loggedIn && router.push('/login')">
        <div class="avatar-circle">{{ (auth.user?.nickname || '登').slice(0, 1) }}</div>
        <div class="profile-info">
          <div class="p-name">{{ auth.loggedIn ? auth.user?.nickname : '点击登录 / 注册竞技账号' }}</div>
          <div class="p-sub" v-if="auth.loggedIn">
            竞技积分 <b>{{ profile.user?.totalPoints ?? auth.user?.totalPoints }}</b> · 邀请码 <b>{{ auth.user?.inviteCode }}</b>
          </div>
          <div class="p-sub" v-else>登录畅享约搭子、211/985基地次卡与邀请免费券</div>
        </div>
        <van-icon name="arrow" color="var(--ios-muted)" />
      </div>

      <!-- 985 / 211 会员黑金卡片入口 -->
      <div class="member-banner" @click="goAuth('/member')">
        <div>
          <div class="mb-tag">{{ memberLabel }}</div>
          <div class="mb-title">
            {{ auth.loggedIn ? `合作基地累计剩余 ${profile.totalRemainingTimes || 0} 次免费` : '开通 985年卡 / 211季卡' }}
          </div>
          <div class="mb-sub">按合作基地维度展示剩余免费次数 · 扫码核销</div>
        </div>
        <span class="mb-btn">会员中心 ›</span>
      </div>

      <!-- 核心资产 3 宫格 -->
      <div class="asset-grid">
        <div class="ios-card asset-item" @click="goAuth('/coupons')">
          <b>{{ profile.unusedCoupons || 0 }}</b>
          <span>可用免费券</span>
        </div>
        <div class="ios-card asset-item" @click="goAuth('/scores')">
          <b>{{ profile.user?.totalPoints || 0 }}</b>
          <span>我的积分</span>
        </div>
        <div class="ios-card asset-item" @click="goAuth('/invite')">
          <b>{{ profile.invitedCount || 0 }}</b>
          <span>已邀好友</span>
        </div>
      </div>

      <!-- iOS Inset Grouped 功能菜单 -->
      <van-cell-group inset style="margin-top: 12px !important">
        <van-cell title="会员中心（985/211卡与基地次卡）" icon="vip-card-o" is-link @click="goAuth('/member')" />
        <van-cell title="我的优惠券（免费体验券）" icon="coupon-o" is-link :value="`${profile.unusedCoupons || 0}张可用`" @click="goAuth('/coupons')" />
        <van-cell title="我的段位与积分流水" icon="medal-o" is-link :value="profile.user?.danName" @click="goAuth('/scores')" />
        <van-cell title="邀请好友裂变（双方得免费券）" icon="gift-o" is-link @click="goAuth('/invite')" />
        <van-cell title="合作基地入驻申请" icon="shop-o" is-link @click="goAuth('/base-apply')" />
      </van-cell-group>

      <!-- 外观主题切换：浅色 / 深色 / 跟随系统 -->
      <div class="ios-card" style="margin-top: 12px">
        <div style="font-size: 13.5px; font-weight: 700; margin-bottom: 10px">外观与深浅色模式</div>
        <div class="ios-segmented" style="grid-template-columns: repeat(3, 1fr)">
          <button class="ios-seg-btn" :class="{ active: theme.mode === 'light' }" @click="theme.setMode('light')">☀️ 浅色模式</button>
          <button class="ios-seg-btn" :class="{ active: theme.mode === 'dark' }" @click="theme.setMode('dark')">🌙 深色模式</button>
          <button class="ios-seg-btn" :class="{ active: theme.mode === 'system' }" @click="theme.setMode('system')">⚙️ 跟随系统</button>
        </div>
      </div>

      <van-cell-group v-if="auth.loggedIn" inset style="margin-top: 12px !important">
        <van-cell title="修改登录密码" icon="lock" is-link @click="pwdShow = true" />
        <van-cell title="退出当前登录" icon="revoke" is-link @click="doLogout" />
      </van-cell-group>
    </div>

    <!-- 修改密码弹窗 -->
    <van-popup v-model:show="pwdShow" position="bottom" round :style="{ padding: '18px 16px 26px' }">
      <div style="font-size: 17px; font-weight: 800; margin-bottom: 12px">修改登录密码</div>
      <van-cell-group inset>
        <van-field v-model="pwdForm.oldPassword" type="password" label="原密码" placeholder="请输入原密码" />
        <van-field v-model="pwdForm.newPassword" type="password" label="新密码" placeholder="请输入至少6位新密码" />
        <van-field v-model="pwdForm.confirmPassword" type="password" label="确认密码" placeholder="再次输入新密码" />
      </van-cell-group>
      <button class="ios-btn-primary" style="margin-top: 14px" @click="submitPwd">确认修改</button>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import request from '@/utils/request'
import { useH5AuthStore } from '@/stores/auth'
import { useH5ThemeStore } from '@/stores/theme'

const router = useRouter()
const auth = useH5AuthStore()
const theme = useH5ThemeStore()
const profile = ref<any>({})
const pwdShow = ref(false)
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const memberLabel = computed(() => {
  const t = profile.value.user?.memberCardType || auth.user?.memberCardType
  if (t === 'CARD_985') return '👑 985 竞技畅打年卡'
  if (t === 'CARD_211') return '💎 211 竞技季卡'
  return '官方基地次卡会员'
})

function goAuth(path: string) {
  if (!auth.loggedIn) {
    showToast('请先登录您的竞技账号')
    router.push('/login')
    return
  }
  router.push(path)
}

async function submitPwd() {
  if (!pwdForm.oldPassword || !pwdForm.newPassword) { showToast('请填写完整密码'); return }
  await request.post('/auth/change-password', pwdForm)
  showSuccessToast('密码修改成功')
  pwdShow.value = false
}

async function doLogout() {
  await showConfirmDialog({ title: '退出登录', message: '确认安全退出当前账号吗？' })
  await auth.logout()
  profile.value = {}
  showSuccessToast('已退出登录')
}

onMounted(async () => {
  if (auth.loggedIn) {
    const res: any = await request.get('/h5/my/profile')
    profile.value = res.data || {}
  }
})
</script>

<style scoped>
.profile-hero { display: flex; align-items: center; gap: 12px; cursor: pointer; }
.avatar-circle {
  width: 54px; height: 54px; border-radius: 50%;
  background: linear-gradient(135deg, #007aff, #34c759); color: #fff;
  display: flex; align-items: center; justify-content: center; font-size: 22px; font-weight: 800; flex-shrink: 0;
}
.profile-info { flex: 1; }
.p-name { font-size: 17px; font-weight: 800; }
.p-sub { font-size: 12px; color: var(--ios-secondary); margin-top: 4px; }

.member-banner {
  margin-top: 12px; border-radius: 20px; padding: 16px;
  background: linear-gradient(135deg, #1b1d24 0%, #2c2519 65%, #5b4319 100%);
  color: #f9e0a6; display: flex; align-items: center; justify-content: space-between;
  border: 0.5px solid rgba(229, 184, 91, 0.45); cursor: pointer;
}
.mb-tag { font-size: 11px; opacity: 0.88; font-weight: 600; }
.mb-title { font-size: 16px; font-weight: 800; margin: 4px 0; color: #fff; }
.mb-sub { font-size: 11px; opacity: 0.78; }
.mb-btn {
  background: rgba(249, 224, 166, 0.2); border: 0.5px solid rgba(249, 224, 166, 0.5);
  padding: 6px 12px; border-radius: 999px; font-size: 12px; font-weight: 700; flex-shrink: 0;
}

.asset-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; margin-top: 12px; }
.asset-item { text-align: center; padding: 12px 6px; cursor: pointer; }
.asset-item b { display: block; font-size: 19px; font-weight: 800; color: var(--ios-blue); }
.asset-item span { font-size: 11.5px; color: var(--ios-secondary); margin-top: 3px; display: block; }
</style>
