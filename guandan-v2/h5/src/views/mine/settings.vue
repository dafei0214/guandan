<template>
  <div class="page no-tab">
    <NavBar title="设置" />
    <template v-if="m">
      <div class="section-title" style="font-size:15px">个人资料</div>
      <van-cell-group inset>
        <van-cell title="头像" center>
          <template #value>
            <van-uploader :max-count="1" :after-read="upAvatar" :preview-image="false">
              <div class="av" :style="{ background: RANK_COLORS[m.rankLevel] }"><img v-if="form.avatar" :src="form.avatar" /><span v-else>{{ m.nickname.slice(0, 1) }}</span></div>
            </van-uploader>
          </template>
        </van-cell>
        <van-field v-model="form.nickname" label="昵称" input-align="right" maxlength="20" />
        <van-field v-model="form.realName" label="真实姓名" input-align="right" maxlength="20" placeholder="选填，仅线下正式赛事核验" />
        <van-cell title="性别" :value="['男', '女', '保密'][form.gender] || '保密'" is-link @click="showGender = true" />
        <van-field v-model="form.city" label="所在城市" input-align="right" maxlength="20" />
        <van-cell title="手机号" :value="m.phone" />
        <van-cell title="注册方式" :value="REG_MAP[m.registerType] || '手机号密码'" />
      </van-cell-group>
      <div style="padding:12px 16px"><van-button round block type="primary" plain @click="saveProfile">保存资料</van-button></div>

      <div class="section-title" style="font-size:15px">隐私设置 <span class="footnote">仅对其他牌友隐藏，本人与平台不受影响</span></div>
      <van-cell-group inset>
        <van-cell title="隐藏手机号" label="开启后他人仅见脱敏号（默认开启）" center>
          <template #right-icon><van-switch v-model="priv.hidePhone" size="22" active-color="var(--ios-red)" @change="savePrivacy" /></template>
        </van-cell>
        <van-cell title="隐藏段位与战绩" label="个人主页与牌友列表不展示段位、积分、胜率" center>
          <template #right-icon><van-switch v-model="priv.hideRecords" size="22" active-color="var(--ios-red)" @change="savePrivacy" /></template>
        </van-cell>
        <van-cell title="隐藏个人相册照片" label="陪打/个人展示照片对陌生人隐藏" center>
          <template #right-icon><van-switch v-model="priv.hidePhotos" size="22" active-color="var(--ios-red)" @change="savePrivacy" /></template>
        </van-cell>
        <van-cell title="隐藏性别与城市" label="个人主页不展示基本资料" center>
          <template #right-icon><van-switch v-model="priv.hideBasic" size="22" active-color="var(--ios-red)" @change="savePrivacy" /></template>
        </van-cell>
      </van-cell-group>

      <div class="section-title" style="font-size:15px">外观</div>
      <van-cell-group inset>
        <van-cell v-for="t in themes" :key="t.v" :title="t.n" clickable @click="app.setTheme(t.v)">
          <template #right-icon><van-icon v-if="app.theme === t.v" name="success" color="var(--ios-red)" /></template>
        </van-cell>
      </van-cell-group>

      <div class="section-title" style="font-size:15px">账号安全</div>
      <van-cell-group inset>
        <van-cell title="修改 / 设置登录密码" is-link @click="showPwd = true" />
        <van-cell title="收货地址管理" is-link to="/shop/address" />
      </van-cell-group>
      <div style="padding:24px 16px"><van-button round block class="logout" @click="logout">退出登录</van-button></div>
    </template>

    <van-action-sheet v-model:show="showGender" :actions="[{ name: '男', v: 0 }, { name: '女', v: 1 }, { name: '保密', v: 2 }]" cancel-text="取消" @select="a => { form.gender = a.v; showGender = false }" />

    <van-popup v-model:show="showPwd" round position="bottom" :close-on-click-overlay="false" closeable>
      <div class="pwd">
        <div class="pt">修改 / 设置密码</div>
        <div class="segment" style="margin-bottom:12px">
          <div :class="{ on: pwdMode === 'old' }" @click="pwdMode = 'old'">原密码验证</div>
          <div :class="{ on: pwdMode === 'sms' }" @click="pwdMode = 'sms'">短信验证码</div>
        </div>
        <van-form @submit="changePwd">
          <van-cell-group inset>
            <van-field v-if="pwdMode === 'old'" v-model="pwd.oldPassword" :type="see ? 'text' : 'password'" label="原密码" :rules="[{ required: true, message: '请输入原密码' }]" />
            <van-field v-else v-model="pwd.smsCode" label="短信码" type="digit" maxlength="6" placeholder="免密用户可用短信设置密码" center :rules="[{ pattern: /^\d{6}$/, message: '请输入6位验证码' }]">
              <template #button><van-button size="small" round plain type="primary" :disabled="smsCd > 0" @click="sendPwdSms">{{ smsCd > 0 ? smsCd + 's' : '获取' }}</van-button></template>
            </van-field>
            <van-field v-model="pwd.newPassword" :type="see ? 'text' : 'password'" label="新密码" placeholder="6-20位，含字母和数字" :rules="[{ pattern: /^(?=.*[A-Za-z])(?=.*\d).{6,20}$/, message: '6-20位，需同时包含字母和数字' }]" />
            <van-field v-model="pwd.confirm" :type="see ? 'text' : 'password'" label="确认密码" :right-icon="see ? 'eye-o' : 'closed-eye'" :rules="[{ validator: v => v === pwd.newPassword, message: '两次输入不一致' }]" @click-right-icon="see = !see" />
          </van-cell-group>
          <div style="padding:16px"><van-button round block type="primary" native-type="submit">确认提交</van-button></div>
        </van-form>
      </div>
    </van-popup>
  </div>
</template>
<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import service, { get, post, put } from '@/api/request'
import { RANK_COLORS } from '@/utils'
import { clearToken } from '@/utils/auth'
import { useUserStore } from '@/store/user'
import { useAppStore } from '@/store/app'
import NavBar from '@/components/NavBar.vue'

const router = useRouter(), user = useUserStore(), app = useAppStore()
const m = computed(() => user.member)
const REG_MAP = { 1: '手机号密码', 2: '短信验证码', 3: '微信手机号', 4: '后台创建' }
const themes = [{ n: '浅色', v: 'light' }, { n: '深色', v: 'dark' }, { n: '跟随系统', v: 'auto' }]
const form = reactive({ nickname: '', realName: '', gender: 2, city: '', avatar: '' })
const priv = reactive({ hidePhone: true, hideRecords: false, hidePhotos: false, hideBasic: false })
const showGender = ref(false), showPwd = ref(false), see = ref(false), pwdMode = ref('old'), smsCd = ref(0)
const pwd = reactive({ oldPassword: '', smsCode: '', newPassword: '', confirm: '' })
let cdTimer = null

const fill = v => v && Object.assign(form, { nickname: v.nickname, realName: v.realName || '', gender: v.gender ?? 2, city: v.city || '', avatar: v.avatar || '' })
watch(m, fill, { immediate: true })

async function loadPrivacy() {
  try {
    const r = await get('/app/mine/privacy', null, { silent: true })
    if (r.data) Object.assign(priv, { hidePhone: !!r.data.hidePhone, hideRecords: !!r.data.hideRecords, hidePhotos: !!r.data.hidePhotos, hideBasic: !!r.data.hideBasic })
  } catch { /* ignore */ }
}

async function savePrivacy() {
  await put('/app/mine/privacy', { ...priv })
  showToast('隐私设置已更新')
}

async function upAvatar(it) {
  const fd = new FormData(); fd.append('file', it.file)
  form.avatar = (await service.post('/common/upload', fd)).data.url
}

async function saveProfile() {
  if (!form.nickname.trim()) return showToast('昵称不能为空')
  await put('/app/mine/profile', form); showSuccessToast('已保存'); user.load()
}

async function sendPwdSms() {
  const r = await post('/app/auth/sms/send', { phone: m.value.phone })
  if (r.data?.demoCode) pwd.smsCode = r.data.demoCode
  showToast(r.data?.demoCode ? '演示验证码：' + r.data.demoCode : '验证码已发送')
  smsCd.value = 60
  clearInterval(cdTimer)
  cdTimer = setInterval(() => { if (--smsCd.value <= 0) clearInterval(cdTimer) }, 1000)
}

async function changePwd() {
  const body = pwdMode.value === 'sms' ? { smsCode: pwd.smsCode, newPassword: pwd.newPassword } : { oldPassword: pwd.oldPassword, newPassword: pwd.newPassword }
  await put('/app/auth/password', body)
  showSuccessToast('修改成功，请重新登录'); clearToken(); user.$reset(); router.replace('/login')
}

async function logout() {
  await showConfirmDialog({ title: '退出登录', message: '确定退出当前账号吗？' })
  await user.logout(); router.replace('/mine')
}

onMounted(() => {
  if (!user.member) user.load()
  loadPrivacy()
  if (m.value && (m.value.registerType === 2 || m.value.registerType === 3)) pwdMode.value = 'sms'
})
onBeforeUnmount(() => clearInterval(cdTimer))
</script>
<style scoped>
.av { width: 44px; height: 44px; border-radius: 50%; color: #fff; font-weight: 600; display: flex; align-items: center; justify-content: center; overflow: hidden; }
.av img { width: 100%; height: 100%; object-fit: cover; }
.logout { color: var(--ios-red); font-weight: 600; background: var(--ios-card); border: none; }
.pwd { padding: 18px 0 calc(8px + env(safe-area-inset-bottom)); }
.pt { text-align: center; font-weight: 600; font-size: 17px; margin-bottom: 12px; }
</style>
