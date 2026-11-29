<template>
  <div class="h5-container">
    <van-nav-bar title="选手登录与注册" left-arrow @click-left="router.back()" />

    <div style="padding: 18px 16px">
      <div class="ios-segmented" style="grid-template-columns: 1fr 1fr; margin-bottom: 16px">
        <button class="ios-seg-btn" :class="{ active: mode === 'login' }" @click="mode = 'login'">账号登录</button>
        <button class="ios-seg-btn" :class="{ active: mode === 'register' }" @click="mode = 'register'">受邀注册领券</button>
      </div>

      <!-- 登录模式（4位数字图形验证码 + 密码显隐 + 保存密码30天 + 登录状态缓存30天） -->
      <div v-if="mode === 'login'" class="ios-card">
        <div class="login-title">欢迎回到智弈掼蛋</div>
        <div class="login-sub">演示选手账号：player01 / 123456（或 admin / admin123）</div>
        <van-cell-group inset>
          <van-field v-model="loginForm.username" label="账号" placeholder="请输入登录账号" />
          <van-field
            v-model="loginForm.password"
            :type="showPwd ? 'text' : 'password'"
            label="密码"
            placeholder="请输入登录密码"
            :right-icon="showPwd ? 'eye-o' : 'closed-eye'"
            @click-right-icon="showPwd = !showPwd"
          />
          <van-field v-model="loginForm.captchaCode" maxlength="4" label="验证码" placeholder="输入4位数字">
            <template #button>
              <img v-if="captchaImg" :src="captchaImg" class="cap-img" @click="loadCaptcha" />
            </template>
          </van-field>
        </van-cell-group>

        <div class="rem-box">
          <van-checkbox v-model="loginForm.savePwd" icon-size="16px">保存密码30天</van-checkbox>
          <van-checkbox v-model="loginForm.rememberLogin" icon-size="16px">保持登录30天</van-checkbox>
        </div>

        <button class="ios-btn-primary" :disabled="submitting" @click="doLogin">安全登录</button>
      </div>

      <!-- 注册并触发邀请裂变双边免费券 -->
      <div v-else class="ios-card">
        <div class="login-title">注册竞技选手账号</div>
        <div class="login-sub">填写好友邀请码（如 GDADMIN1），注册成功后双方各获赠1张免费体验券！</div>
        <van-cell-group inset>
          <van-field v-model="regForm.username" label="账号" placeholder="设置登录账号(至少3位)" />
          <van-field v-model="regForm.nickname" label="昵称" placeholder="设置选手昵称" />
          <van-field v-model="regForm.password" type="password" label="密码" placeholder="设置密码(至少6位)" />
          <van-field v-model="regForm.phone" label="手机号" placeholder="选填" />
          <van-field v-model="regForm.inviteCode" label="邀请码" placeholder="选填，如 GDADMIN1" />
        </van-cell-group>
        <button class="ios-btn-primary" style="margin-top: 16px" :disabled="submitting" @click="doRegister">立即注册并领免费券</button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showSuccessToast, showToast } from 'vant'
import request from '@/utils/request'
import { useH5AuthStore } from '@/stores/auth'

const SAVED_KEY = 'zhiyi_gd_h5_saved_pwd_30d'
const route = useRoute()
const router = useRouter()
const auth = useH5AuthStore()

const mode = ref<'login' | 'register'>(route.query.inviteCode ? 'register' : 'login')
const showPwd = ref(false)
const submitting = ref(false)
const captchaUuid = ref('')
const captchaImg = ref('')

const loginForm = reactive({ username: 'player01', password: '', captchaCode: '', savePwd: true, rememberLogin: true })
const regForm = reactive({ username: '', nickname: '', password: '', phone: '', inviteCode: String(route.query.inviteCode || '') })

async function loadCaptcha() {
  const res: any = await request.get('/auth/captcha')
  captchaUuid.value = res.data.uuid
  captchaImg.value = res.data.image
}

async function doLogin() {
  if (!loginForm.username || !loginForm.password || loginForm.captchaCode.length !== 4) {
    showToast('请填写完整账号、密码及4位数字验证码')
    return
  }
  submitting.value = true
  try {
    await auth.login({
      username: loginForm.username,
      password: loginForm.password,
      captchaUuid: captchaUuid.value,
      captchaCode: loginForm.captchaCode,
      rememberLogin: loginForm.rememberLogin
    })
    if (loginForm.savePwd) {
      localStorage.setItem(SAVED_KEY, btoa(JSON.stringify({ u: loginForm.username, p: loginForm.password, exp: Date.now() + 30 * 86400000 })))
    } else {
      localStorage.removeItem(SAVED_KEY)
    }
    showSuccessToast('登录成功')
    router.replace('/mine')
  } catch {
    loginForm.captchaCode = ''
    loadCaptcha()
  } finally {
    submitting.value = false
  }
}

async function doRegister() {
  if (!regForm.username || !regForm.password) { showToast('请填写账号和密码'); return }
  submitting.value = true
  try {
    const res: any = await auth.register(regForm)
    showSuccessToast(res.message || '注册成功')
    router.replace('/mine')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  try {
    const raw = localStorage.getItem(SAVED_KEY)
    if (raw) {
      const p = JSON.parse(atob(raw))
      if (p.exp > Date.now()) { loginForm.username = p.u; loginForm.password = p.p }
    }
  } catch {}
  loadCaptcha()
})
</script>

<style scoped>
.login-title { font-size: 19px; font-weight: 800; }
.login-sub { font-size: 12px; color: var(--ios-secondary); margin: 4px 0 14px; }
.cap-img { height: 32px; border-radius: 6px; display: block; cursor: pointer; }
.rem-box { display: flex; justify-content: space-between; margin: 14px 4px 16px; font-size: 12.5px; }
</style>
