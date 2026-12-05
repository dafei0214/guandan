<template>
  <div class="login-page">
    <div class="theme-switch">
      <el-segmented v-model="theme" :options="themeOpts" size="small" @change="app.setTheme" />
    </div>
    <div class="login-box">
      <div class="brand">
        <div class="brand-inner">
          <div class="logo"><img src="/logo.png" alt="山城约掼" /></div>
          <h1>山城约掼</h1>
          <p>全域运营管理平台 · 约搭子 · 赛事 · 基地 · 推广</p>
          <div class="cards">
            <div class="pc c1">A<span>♠</span></div>
            <div class="pc c2 red">K<span>♥</span></div>
            <div class="pc c3">Q<span>♣</span></div>
            <div class="pc c4 red">J<span>♦</span></div>
          </div>
          <div class="slogan">山城竞技 · 以牌会友</div>
        </div>
      </div>
      <div class="form-side">
        <h2>欢迎登录</h2>
        <div class="sub">请使用管理员账号登录后台
          <el-popover placement="bottom-start" :width="360" trigger="hover">
            <template #reference><el-icon class="help-icon demo-tip"><QuestionFilled /></el-icon></template>
            <div class="demo">
              <b>演示账号</b>（密码可在“个人中心”修改）
              <div v-for="d in demos" :key="d.u" class="demo-row" @click="form.username = d.u; form.password = d.p">
                <span>{{ d.role }}</span><code>{{ d.u }} / {{ d.p }}</code>
              </div>
              <div class="demo-h5">会员端 H5：<a href="/h5/" target="_blank">/h5/</a>（13800000001 / Gd123456）</div>
            </div>
          </el-popover>
        </div>
        <el-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="submit">
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="登录账号" :prefix-icon="User" clearable />
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="form.password" :type="showPwd ? 'text' : 'password'" placeholder="登录密码" :prefix-icon="Lock">
              <template #suffix>
                <el-icon class="eye" :title="showPwd ? '隐藏密码' : '显示密码'" @click="showPwd = !showPwd">
                  <View v-if="showPwd" /><Hide v-else />
                </el-icon>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item prop="code">
            <div class="code-row">
              <el-input v-model="form.code" placeholder="4位数字验证码" maxlength="4" :prefix-icon="Key" />
              <img v-if="captcha" :src="captcha" class="code-img" title="看不清？点击刷新" @click="loadCaptcha" />
              <div v-else class="code-img loading" @click="loadCaptcha">加载中</div>
            </div>
          </el-form-item>
          <div class="opts">
            <el-checkbox v-model="savePwd">记住密码（30天）</el-checkbox>
            <el-checkbox v-model="form.rememberMe">保持登录（30天）</el-checkbox>
            <el-tooltip placement="top" content="记住密码：30天内自动填充账号密码；保持登录：30天内打开后台免登录。公共电脑请勿勾选。">
              <el-icon class="help-icon"><QuestionFilled /></el-icon>
            </el-tooltip>
          </div>
          <el-button type="primary" class="btn" :loading="loading" @click="submit">登 录</el-button>
        </el-form>
        <div class="foot">本平台仅提供竞技、积分、段位服务 · 严禁赌博</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
const demos = [
  { role: '超级管理员', u: 'admin', p: 'admin123' },
  { role: '基地馆长（仅本基地数据）', u: 'baseowner', p: 'Gd123456' }
]
import { useRoute, useRouter } from 'vue-router'
import { User, Lock, Key } from '@element-plus/icons-vue'
import { get, post } from '@/api/request'
import { setToken, saveRemember, loadRemember, clearRemember } from '@/utils/auth'
import { useAppStore } from '@/store/app'

const app = useAppStore()
const theme = ref(app.theme)
const themeOpts = [{ label: '浅色', value: 'light' }, { label: '深色', value: 'dark' }, { label: '跟随系统', value: 'auto' }]
const router = useRouter()
const route = useRoute()
const formRef = ref()
const loading = ref(false)
const showPwd = ref(false)
const savePwd = ref(false)
const captcha = ref('')
const form = reactive({ username: '', password: '', code: '', uuid: '', rememberMe: false })
const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  code: [{ required: true, message: '请输入验证码', trigger: 'blur' }, { pattern: /^\d{4}$/, message: '验证码为4位数字', trigger: 'blur' }]
}

async function loadCaptcha() {
  captcha.value = ''
  const r = await get('/auth/captcha')
  captcha.value = r.data.img
  form.uuid = r.data.uuid
  form.code = ''
}

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    const r = await post('/auth/login', form)
    setToken(r.data.token, form.rememberMe, r.data.expireTime)
    savePwd.value ? saveRemember(form.username, form.password) : clearRemember()
    localStorage.setItem('gd-remember-login', form.rememberMe ? '1' : '0')
    router.replace(route.query.redirect || '/')
  } catch {
    loadCaptcha()
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  const r = loadRemember()
  if (r) { form.username = r.username; form.password = r.password; savePwd.value = true }
  form.rememberMe = localStorage.getItem('gd-remember-login') === '1'
  loadCaptcha()
})
</script>

<style scoped>
.login-page { height: 100vh; display: flex; align-items: center; justify-content: center; background: radial-gradient(circle at 20% 20%, rgba(232,69,60,.18), transparent 40%), radial-gradient(circle at 80% 80%, rgba(88,86,214,.15), transparent 40%), var(--gd-bg); position: relative; }
.theme-switch { position: absolute; top: 18px; right: 24px; }
.login-box { width: 920px; height: 540px; display: flex; border-radius: 20px; overflow: hidden; background: var(--gd-card); box-shadow: 0 20px 60px rgba(0,0,0,.12); border: 1px solid var(--gd-border); }
.brand { flex: 1.1; background: linear-gradient(145deg, #c8102e 0%, #9b0b22 55%, #5f0615 100%); color: #fff; display: flex; align-items: center; justify-content: center; position: relative; overflow: hidden; }
.brand-inner { text-align: center; }
.logo { width: 84px; height: 84px; margin: 0 auto 18px; border-radius: 22px; overflow: hidden; border: 2px solid rgba(246, 213, 142, .65); box-shadow: 0 14px 34px rgba(0, 0, 0, .32); }
.logo img { width: 100%; height: 100%; object-fit: cover; display: block; }
.brand h1 { margin: 0 0 8px; font-size: 32px; letter-spacing: 4px; }
.brand p { margin: 0; opacity: .85; }
.cards { position: relative; height: 170px; margin-top: 30px; }
.pc { position: absolute; left: 50%; width: 82px; height: 116px; background: #fff; border-radius: 10px; color: #222; font-size: 26px; font-weight: 700; padding: 8px 10px; text-align: left; box-shadow: 0 10px 24px rgba(0,0,0,.25); display: flex; flex-direction: column; justify-content: space-between; }
.pc span { align-self: flex-end; font-size: 30px; }
.pc.red { color: #e8453c; }
.c1 { transform: translateX(-130%) rotate(-18deg); top: 18px; }
.c2 { transform: translateX(-75%) rotate(-6deg); top: 4px; }
.c3 { transform: translateX(-20%) rotate(6deg); top: 4px; }
.c4 { transform: translateX(35%) rotate(18deg); top: 18px; }
.slogan { margin-top: 10px; opacity: .8; letter-spacing: 6px; }
.form-side { flex: 1; padding: 54px 52px 30px; display: flex; flex-direction: column; }
.form-side h2 { margin: 0; font-size: 26px; }
.sub { color: var(--gd-text-2); margin: 6px 0 28px; }
.code-row { display: flex; gap: 10px; width: 100%; }
.code-img { width: 120px; height: 40px; border-radius: 6px; cursor: pointer; border: 1px solid var(--gd-border); flex-shrink: 0; }
.code-img.loading { display: flex; align-items: center; justify-content: center; color: var(--gd-text-2); font-size: 12px; }
.eye { cursor: pointer; }
.opts { display: flex; align-items: center; gap: 4px; margin: -4px 0 18px; }
.opts .el-checkbox { margin-right: 12px; }
.btn { width: 100%; height: 44px; font-size: 16px; letter-spacing: 6px; border-radius: 10px; }
.foot { margin-top: auto; text-align: center; color: var(--gd-text-2); font-size: 12px; }
.demo-tip { vertical-align: -2px; margin-left: 4px; cursor: help; }
.demo { font-size: 13px; line-height: 1.6; }
.demo-row { display: flex; justify-content: space-between; padding: 4px 6px; margin-top: 4px; border-radius: 6px; cursor: pointer; }
.demo-row:hover { background: var(--el-fill-color-light); }
.demo-row code { color: var(--el-color-primary); }
.demo-h5 { margin-top: 6px; color: var(--el-text-color-secondary); font-size: 12px; }
</style>
