<template>
  <div class="login page no-tab">
    <div class="close" @click="$router.replace('/home')"><van-icon name="cross" /></div>
    <div class="hero">
      <div class="logo"><img src="/logo.png" alt="山城约掼" /></div>
      <h1>{{ mode === 'register' ? '免实名加入山城约掼' : mode === 'sms' ? '验证码快捷登录' : '欢迎回到山城约掼' }}</h1>
      <p class="caption">山城约掼 · 约搭子 · 打比赛 · 升段位 · 攒掼豆</p>
    </div>

    <div class="segment">
      <div :class="{ on: mode === 'login' }" @click="mode = 'login'">密码登录</div>
      <div :class="{ on: mode === 'sms' }" @click="mode = 'sms'">验证码登录</div>
      <div :class="{ on: mode === 'register' }" @click="mode = 'register'">密码注册</div>
    </div>

    <van-form v-if="mode === 'sms'" @submit="submitSms">
      <van-cell-group inset>
        <van-field v-model="form.phone" label="手机号" type="tel" maxlength="11" placeholder="未注册将自动免密创建账号" clearable
                   :rules="[{ pattern: /^1\d{10}$/, message: '请输入正确的手机号' }]" />
        <van-field v-model="form.smsCode" label="短信码" type="digit" maxlength="6" placeholder="6位数字验证码" center
                   :rules="[{ pattern: /^\d{6}$/, message: '请输入6位短信验证码' }]">
          <template #button>
            <van-button size="small" round plain type="primary" :disabled="smsCd > 0" :loading="smsBusy" @click="sendSms">
              {{ smsCd > 0 ? smsCd + 's' : '获取验证码' }}
            </van-button>
          </template>
        </van-field>
        <van-field v-model="form.inviteCode" label="推广码" placeholder="选填，受邀注册送新人券+20掼豆" maxlength="16" />
      </van-cell-group>
      <div v-if="demoCode" class="demo-tip">
        <van-icon name="info-o" /> 演示环境模拟短信验证码：<b>{{ demoCode }}</b>（已自动填入）
      </div>
      <div class="opts">
        <van-checkbox v-model="form.rememberMe" icon-size="18" checked-color="#ff3b30">保持登录 30 天</van-checkbox>
        <span class="footnote">无需实名 · 隐私默认保护</span>
      </div>
      <div style="margin:0 16px">
        <van-button round block type="primary" size="large" native-type="submit" :loading="loading">验证并登录 / 注册</van-button>
      </div>
    </van-form>

    <van-form v-else ref="formRef" @submit="submitPwd">
      <van-cell-group inset>
        <van-field v-model="form.phone" name="phone" label="手机号" type="tel" maxlength="11" placeholder="请输入手机号" clearable
                   :rules="[{ pattern: /^1\d{10}$/, message: '请输入正确的手机号' }]" />
        <van-field v-model="form.password" name="password" label="密码" :type="showPwd ? 'text' : 'password'" placeholder="请输入密码"
                   :rules="[{ required: true, message: '请输入密码' }]">
          <template #right-icon><van-icon :name="showPwd ? 'eye-o' : 'closed-eye'" size="20" @click="showPwd = !showPwd" /></template>
        </van-field>
        <van-field v-if="mode === 'register'" v-model="form.nickname" label="昵称" placeholder="选填，不填自动生成（免实名）" maxlength="20" />
        <van-field v-if="mode === 'register'" v-model="form.inviteCode" label="推广码" placeholder="选填，送新人券 + 20 掼豆" maxlength="16" />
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
        <van-button round block type="primary" size="large" native-type="submit" :loading="loading">{{ mode === 'login' ? '登录' : '免实名注册并登录' }}</van-button>
      </div>
      <p v-if="mode === 'register'" class="footnote tip">密码 6-20 位，需同时包含字母和数字；默认隐藏手机号，可在「设置 → 隐私设置」调整</p>
    </van-form>

    <div class="divider"><span>快捷授权</span></div>
    <div style="margin:0 16px">
      <van-button round block class="wx-btn" icon="wechat" @click="openWxPop">微信手机号一键登录（模拟授权）</van-button>
    </div>

    <div v-if="form.channelCode" class="footnote tip" style="color:var(--ios-green)">已关联推广渠道：{{ form.channelCode }}</div>
    <p class="footnote tip">本平台仅提供竞技、积分、段位服务，严禁任何形式的赌博行为</p>

    <van-dialog v-model:show="wxPop.show" title="模拟微信手机号授权" show-cancel-button confirm-button-text="允许并登录" confirm-button-color="#07c160" :before-close="submitWx">
      <div class="wx-body">
        <div class="caption" style="margin-bottom:10px">小程序上线后将调用微信原生手机号组件；当前 H5 演示环境模拟授权绑定（已存在同手机号账号自动合并）。</div>
        <van-field v-model="wxPop.phone" label="手机号" type="tel" maxlength="11" placeholder="输入11位手机号" class="wx-in" />
        <van-field v-model="wxPop.nickname" label="微信昵称" maxlength="20" placeholder="选填，新用户使用" class="wx-in" />
      </div>
    </van-dialog>
  </div>
</template>
<script setup>
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showSuccessToast, showToast } from 'vant'
import { get, post } from '@/api/request'
import { setToken, saveRemember, loadRemember, clearRemember } from '@/utils/auth'
import { clearPromoAttr, loadPromoAttr, savePromoAttr } from '@/utils/promo'
import { useUserStore } from '@/store/user'

const route = useRoute(), router = useRouter(), user = useUserStore()
const mode = ref(route.query.invite || route.query.c ? 'sms' : 'login')
const showPwd = ref(false), savePwd = ref(false), loading = ref(false), captcha = ref('')
const smsCd = ref(0), smsBusy = ref(false), demoCode = ref('')
let cdTimer = null

const form = reactive({
  phone: '', password: '', code: '', uuid: '', smsCode: '',
  rememberMe: true, nickname: '', inviteCode: '', channelCode: ''
})
const wxPop = reactive({ show: false, phone: '', nickname: '' })

async function loadCaptcha() {
  captcha.value = ''
  const r = await get('/auth/captcha')
  captcha.value = r.data.img
  form.uuid = r.data.uuid
  form.code = ''
}

function finishAuth(data, msg) {
  setToken(data.token, form.rememberMe, data.expireTime)
  if (data.isNew || mode.value === 'register') clearPromoAttr()
  user.load().then(() => {
    showSuccessToast(msg)
    router.replace(route.query.redirect || '/mine')
  })
}

async function submitPwd() {
  loading.value = true
  try {
    const r = await post(mode.value === 'login' ? '/app/auth/login' : '/app/auth/register', form)
    savePwd.value ? saveRemember(form.phone, form.password) : clearRemember()
    finishAuth(r.data, mode.value === 'login' ? '登录成功' : '注册成功')
  } catch { loadCaptcha() } finally { loading.value = false }
}

async function sendSms() {
  if (!/^1\d{10}$/.test(form.phone.trim())) return showToast('请先输入正确的手机号')
  smsBusy.value = true
  try {
    const r = await post('/app/auth/sms/send', { phone: form.phone.trim() })
    if (r.data?.demoCode) {
      demoCode.value = r.data.demoCode
      form.smsCode = r.data.demoCode
    }
    showSuccessToast(r.data?.mock ? '演示验证码已填入' : '验证码已发送')
    smsCd.value = 60
    clearInterval(cdTimer)
    cdTimer = setInterval(() => { if (--smsCd.value <= 0) clearInterval(cdTimer) }, 1000)
  } finally { smsBusy.value = false }
}

async function submitSms() {
  loading.value = true
  try {
    const r = await post('/app/auth/sms/login', {
      phone: form.phone.trim(), smsCode: form.smsCode.trim(),
      rememberMe: form.rememberMe, inviteCode: form.inviteCode.trim() || undefined,
      channelCode: form.channelCode.trim() || undefined
    })
    finishAuth(r.data, r.data?.isNew ? '已自动免实名注册并登录' : '登录成功')
  } finally { loading.value = false }
}

function openWxPop() {
  wxPop.phone = form.phone || ''
  wxPop.nickname = ''
  wxPop.show = true
}

async function submitWx(action) {
  if (action !== 'confirm') return true
  if (!/^1\d{10}$/.test(wxPop.phone.trim())) { showToast('请输入11位手机号'); return false }
  try {
    const r = await post('/app/auth/wx-phone', {
      phone: wxPop.phone.trim(), nickname: wxPop.nickname.trim() || undefined,
      rememberMe: form.rememberMe, inviteCode: form.inviteCode.trim() || undefined,
      channelCode: form.channelCode.trim() || undefined
    })
    finishAuth(r.data, r.msg || '微信授权登录成功')
    return true
  } catch { return false }
}

onMounted(() => {
  const qCode = route.query.invite || route.query.c
  const qCh = route.query.ch
  if (qCode || qCh) savePromoAttr(qCode, qCh)
  const attr = loadPromoAttr()
  if (qCode || attr?.code) form.inviteCode = String(qCode || attr.code).toUpperCase()
  if (qCh || attr?.channel) form.channelCode = String(qCh || attr.channel).toUpperCase()

  const r = loadRemember()
  if (r && mode.value === 'login') { form.phone = r.phone; form.password = r.password; savePwd.value = true }
  loadCaptcha()
})
onBeforeUnmount(() => clearInterval(cdTimer))
</script>
<style scoped>
.close { position: absolute; top: 14px; right: 16px; width: 32px; height: 32px; border-radius: 50%; background: var(--ios-fill); display: flex; align-items: center; justify-content: center; color: var(--ios-text-2); }
.hero { text-align: center; padding: 52px 0 20px; }
.logo { width: 78px; height: 78px; margin: 0 auto 14px; border-radius: 20px; overflow: hidden; box-shadow: 0 12px 28px rgba(200,16,46,.32); border: 1.5px solid rgba(246,213,142,.55); }
.logo img { width: 100%; height: 100%; object-fit: cover; display: block; }
.hero h1 { margin: 0 0 6px; font-size: 26px; }
.cap { width: 96px; height: 32px; border-radius: 6px; display: block; }
.opts { display: flex; justify-content: space-between; align-items: center; padding: 14px 24px 18px; font-size: 13px; }
.demo-tip { margin: 10px 16px 0; padding: 8px 12px; border-radius: 10px; background: rgba(52,199,89,.12); color: var(--ios-green); font-size: 12px; }
.divider { display: flex; align-items: center; gap: 12px; margin: 22px 28px 14px; color: var(--ios-text-3); font-size: 12px; }
.divider::before, .divider::after { content: ''; flex: 1; height: .5px; background: var(--ios-sep); }
.wx-btn { background: #07c160; color: #fff; border: none; font-weight: 600; height: 44px; }
.wx-body { padding: 12px 16px 16px; }
.wx-in { background: var(--ios-fill); border-radius: 10px; margin-bottom: 8px; }
.tip { text-align: center; margin: 12px 24px 0; line-height: 1.5; }
</style>
