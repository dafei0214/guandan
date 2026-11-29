<template>
  <div class="login-page">
    <div class="login-theme-bar">
      <el-segmented v-model="themeMode" :options="themeOptions" size="small" @change="(v: any) => theme.setMode(v)" />
    </div>

    <div class="login-card">
      <!-- 左侧品牌视觉 -->
      <div class="login-hero">
        <div class="hero-badge">纯绿色智力竞技平台 · 微信合规标杆</div>
        <h1 class="hero-title">智弈掼蛋<br />运营管理中心</h1>
        <p class="hero-desc">
          集合作基地入驻审核、约搭子满员订阅通知、211/985 会员基地次卡核销、官方赛事与段位积分体系、定时磁盘清理与服务自愈监控于一体的企业级管理平台。
        </p>
        <div class="hero-stats">
          <div class="hero-stat"><div class="num">27+</div><div class="lbl">核心数据模型</div></div>
          <div class="hero-stat"><div class="num">RBAC</div><div class="lbl">页面与按钮双控</div></div>
          <div class="hero-stat"><div class="num">H5+PC</div><div class="lbl">双端双主题同步</div></div>
        </div>
      </div>

      <!-- 右侧表单 -->
      <div class="login-form-panel">
        <div class="form-head">
          <h2>欢迎登录</h2>
          <HelpTip
            title="演示账号说明"
            content="超级管理员：admin / admin123；运营专员：operator / 123456；基地馆长：baseowner / 123456；普通选手：player01 / 123456。"
            :width="300"
          />
        </div>
        <p class="form-sub">请使用管理员或基地馆长账号安全登录</p>

        <el-form :model="form" @submit.prevent="onSubmit" size="large" class="login-form">
          <el-form-item>
            <el-input v-model="form.username" placeholder="请输入登录账号" clearable>
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>

          <el-form-item>
            <!-- 支持显示/隐藏密码 -->
            <el-input
              v-model="form.password"
              type="password"
              show-password
              placeholder="请输入登录密码"
              @keyup.enter="onSubmit"
            >
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>

          <el-form-item>
            <!-- 4位纯数字图形验证码 -->
            <div class="captcha-row">
              <el-input
                v-model="form.captchaCode"
                maxlength="4"
                placeholder="4位数字验证码"
                @keyup.enter="onSubmit"
              >
                <template #prefix><el-icon><Key /></el-icon></template>
              </el-input>
              <div class="captcha-img-wrap" title="点击刷新4位数字图形验证码" @click="loadCaptcha">
                <img v-if="captchaImage" :src="captchaImage" alt="验证码" />
                <span v-else class="captcha-loading">加载中</span>
              </div>
              <HelpTip content="请输入右侧图形中的4位纯数字验证码，看不清请点击图片刷新。" :width="220" />
            </div>
          </el-form-item>

          <!-- 保存密码30天 & 缓存登录状态30天 -->
          <div class="remember-row">
            <el-checkbox v-model="form.savePassword">保存密码 30 天</el-checkbox>
            <el-checkbox v-model="form.rememberLogin">缓存登录状态 30 天</el-checkbox>
          </div>

          <el-button type="primary" class="submit-btn" :loading="loading" @click="onSubmit">
            立即安全登录
          </el-button>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import HelpTip from '@/components/HelpTip.vue'

const SAVED_CRED_KEY = 'zhiyi_gd_pc_saved_cred_30d'
const router = useRouter()
const auth = useAuthStore()
const theme = useThemeStore()

const themeMode = ref(theme.mode)
const themeOptions = [
  { label: '浅色', value: 'light' },
  { label: '深色', value: 'dark' },
  { label: '系统', value: 'system' }
]

const loading = ref(false)
const captchaUuid = ref('')
const captchaImage = ref('')

const form = reactive({
  username: 'admin',
  password: '',
  captchaCode: '',
  savePassword: true,
  rememberLogin: true
})

async function loadCaptcha() {
  try {
    const res: any = await request.get('/auth/captcha')
    captchaUuid.value = res.data.uuid
    captchaImage.value = res.data.image
  } catch {}
}

function restoreSavedCredentials() {
  try {
    const raw = localStorage.getItem(SAVED_CRED_KEY)
    if (!raw) return
    const parsed = JSON.parse(atob(raw))
    if (parsed.exp && Date.now() < parsed.exp) {
      form.username = parsed.u || 'admin'
      form.password = parsed.p || ''
      form.savePassword = true
    } else {
      localStorage.removeItem(SAVED_CRED_KEY)
    }
  } catch {
    localStorage.removeItem(SAVED_CRED_KEY)
  }
}

function persistCredentialsIfNeeded() {
  if (form.savePassword) {
    const payload = {
      u: form.username,
      p: form.password,
      exp: Date.now() + 30 * 24 * 3600 * 1000
    }
    localStorage.setItem(SAVED_CRED_KEY, btoa(JSON.stringify(payload)))
  } else {
    localStorage.removeItem(SAVED_CRED_KEY)
  }
}

async function onSubmit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入登录账号和密码')
    return
  }
  if (!/^\d{4}$/.test(form.captchaCode.trim())) {
    ElMessage.warning('请输入完整的4位纯数字验证码')
    return
  }
  loading.value = true
  try {
    await auth.login({
      username: form.username.trim(),
      password: form.password,
      captchaUuid: captchaUuid.value,
      captchaCode: form.captchaCode.trim(),
      rememberLogin: form.rememberLogin
    })
    persistCredentialsIfNeeded()
    ElMessage.success(form.rememberLogin ? '登录成功（已缓存登录状态30天）' : '登录成功')
    router.replace('/dashboard')
  } catch {
    form.captchaCode = ''
    loadCaptcha()
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  restoreSavedCredentials()
  loadCaptcha()
})
</script>

<style scoped>
.login-page {
  width: 100vw;
  height: 100vh;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  background: radial-gradient(circle at 18% 20%, rgba(37, 99, 235, 0.14), transparent 45%),
              radial-gradient(circle at 82% 80%, rgba(16, 185, 129, 0.12), transparent 45%),
              var(--bg-canvas);
  position: relative;
}
.login-theme-bar {
  position: absolute;
  top: 18px;
  right: 24px;
}
.login-card {
  width: 860px;
  height: 490px;
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  border-radius: 20px;
  overflow: hidden;
  display: flex;
  box-shadow: 0 24px 60px rgba(15, 23, 42, 0.12);
}
.login-hero {
  width: 46%;
  padding: 36px 32px;
  background: linear-gradient(145deg, #0b1f3a 0%, #1d4ed8 58%, #0284c7 100%);
  color: #fff;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}
.hero-badge {
  display: inline-block;
  align-self: flex-start;
  font-size: 11px;
  font-weight: 600;
  padding: 4px 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.18);
  backdrop-filter: blur(8px);
}
.hero-title {
  font-size: 30px;
  line-height: 1.28;
  font-weight: 800;
  margin-top: 14px;
}
.hero-desc {
  font-size: 13px;
  line-height: 1.7;
  color: rgba(255, 255, 255, 0.85);
}
.hero-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  padding-top: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.2);
}
.hero-stat .num {
  font-size: 18px;
  font-weight: 800;
}
.hero-stat .lbl {
  font-size: 11px;
  opacity: 0.8;
  margin-top: 2px;
}

.login-form-panel {
  flex: 1;
  padding: 38px 42px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.form-head {
  display: flex;
  align-items: center;
  gap: 8px;
}
.form-head h2 {
  font-size: 22px;
  font-weight: 700;
}
.form-sub {
  font-size: 12.5px;
  color: var(--text-muted);
  margin: 6px 0 22px;
}
.captcha-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
}
.captcha-img-wrap {
  width: 128px;
  height: 40px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid var(--border-color);
  cursor: pointer;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg-elevated);
}
.captcha-img-wrap img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.captcha-loading {
  font-size: 12px;
  color: var(--text-muted);
}
.remember-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 2px 0 18px;
}
.submit-btn {
  width: 100%;
  height: 42px;
  font-size: 14px;
  font-weight: 600;
  border-radius: 10px;
}
</style>
