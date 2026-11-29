<template>
  <div class="login page no-tab">
    <div class="close" @click="$router.replace('/home')"><van-icon name="cross" /></div>
    <div class="hero">
      <div class="logo">♠</div>
      <h1>{{ mode === 'login' ? '欢迎回来' : '加入掼蛋' }}</h1>
      <p class="caption">约搭子 · 打比赛 · 升段位</p>
    </div>
    <div class="segment">
      <div :class="{ on: mode === 'login' }" @click="mode = 'login'">登录</div>
      <div :class="{ on: mode === 'register' }" @click="mode = 'register'">注册</div>
    </div>
    <van-form ref="formRef" @submit="submit">
      <van-cell-group inset>
        <van-field v-model="form.phone" name="phone" label="手机号" type="tel" maxlength="11" placeholder="请输入手机号" clearable
                   :rules="[{ pattern: /^1\d{10}$/, message: '请输入正确的手机号' }]" />
        <van-field v-model="form.password" name="password" label="密码" :type="showPwd ? 'text' : 'password'" placeholder="请输入密码"
                   :rules="[{ required: true, message: '请输入密码' }]">
          <template #right-icon><van-icon :name="showPwd ? 'eye-o' : 'closed-eye'" size="20" @click="showPwd = !showPwd" /></template>
        </van-field>
        <van-field v-if="mode === 'register'" v-model="form.nickname" label="昵称" placeholder="选填，不填自动生成" maxlength="20" />
        <van-field v-if="mode === 'register'" v-model="form.inviteCode" label="邀请码" placeholder="选填，填写可得免费券" maxlength="8" />
        <van-field v-model="form.code" name="code" label="验证码" type="digit" maxlength="4" placeholder="4位数字" center
                   :rules="[{ pattern: /^\d{4}$/, message: '请输入4位数字验证码' }]">
          <template #button><img v-if="captcha" :src="captcha" class="cap" @click="loadCaptcha" /><van-loading v-else size="20" /></template>
        </van-field>
      </van-cell-group>
      <div class="opts">
        <van-checkbox v-model="savePwd" icon-size="18" checked-color="#ff3b30">记住密码 30 天</van-checkbox>
        <van-checkbox v-model="form.rememberMe" icon-size="18" checked-color="#ff3b30">保持登录 30 天</van-checkbox>
      </div>
      <div style="margin:0 16px">
        <van-button round block type="primary" size="large" native-type="submit" :loading="loading">{{ mode === 'login' ? '登录' : '注册并登录' }}</van-button>
      </div>
      <p v-if="mode === 'register'" class="footnote tip">密码 6-20 位，需同时包含字母和数字</p>
      <p class="footnote tip">本平台仅提供竞技、积分、段位服务，严禁任何形式的赌博行为</p>
    </van-form>
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import { setToken, saveRemember, loadRemember, clearRemember } from '@/utils/auth'
import { useUserStore } from '@/store/user'
const route = useRoute(), router = useRouter(), user = useUserStore()
const mode = ref(route.query.invite ? 'register' : 'login')
const showPwd = ref(false), savePwd = ref(false), loading = ref(false), captcha = ref('')
const form = reactive({ phone: '', password: '', code: '', uuid: '', rememberMe: true, nickname: '', inviteCode: route.query.invite || '' })
async function loadCaptcha() { captcha.value = ''; const r = await get('/auth/captcha'); captcha.value = r.data.img; form.uuid = r.data.uuid; form.code = '' }
async function submit() {
  loading.value = true
  try {
    const r = await post(mode.value === 'login' ? '/app/auth/login' : '/app/auth/register', form)
    setToken(r.data.token, form.rememberMe, r.data.expireTime)
    savePwd.value ? saveRemember(form.phone, form.password) : clearRemember()
    await user.load()
    showSuccessToast(mode.value === 'login' ? '登录成功' : '注册成功')
    router.replace(route.query.redirect || '/mine')
  } catch { loadCaptcha() } finally { loading.value = false }
}
onMounted(() => {
  const r = loadRemember()
  if (r && mode.value === 'login') { form.phone = r.phone; form.password = r.password; savePwd.value = true }
  loadCaptcha()
})
</script>
<style scoped>
.close { position: absolute; top: 14px; right: 16px; width: 32px; height: 32px; border-radius: 50%; background: var(--ios-fill); display: flex; align-items: center; justify-content: center; color: var(--ios-text-2); }
.hero { text-align: center; padding: 64px 0 24px; }
.logo { width: 72px; height: 72px; margin: 0 auto 16px; border-radius: 18px; background: linear-gradient(135deg, #ff6b5e, #ff3b30); color: #fff; font-size: 40px; display: flex; align-items: center; justify-content: center; box-shadow: 0 10px 24px rgba(255,59,48,.3); }
.hero h1 { margin: 0 0 6px; font-size: 28px; }
.cap { width: 96px; height: 32px; border-radius: 6px; display: block; }
.opts { display: flex; justify-content: space-between; padding: 14px 24px 22px; font-size: 14px; }
.tip { text-align: center; margin: 14px 24px 0; }
</style>
