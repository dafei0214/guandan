<template>
  <div class="page no-tab">
    <NavBar title="实名认证与未成年人保护" />
    <div class="hero" :class="'st-' + info.realAuthStatus">
      <div class="h-row">
        <van-icon :name="info.realAuthStatus === 1 ? 'checked' : info.realAuthStatus === 2 ? 'clock' : 'shield-o'" size="32" />
        <div>
          <div class="ht">
            {{ info.realAuthStatus === 1 ? '已完成实名认证' : info.realAuthStatus === 2 ? '实名认证审核中' : '尚未完成实名认证' }}
          </div>
          <div class="hs">
            <template v-if="info.realAuthStatus === 1">
              {{ info.isMinor === 2 ? `已开启未满 ${info.blockUnderAge} 周岁消费保护` : '可用于正式备案赛、GB-GP 18级等级认定与掼豆核销' }}
            </template>
            <template v-else-if="info.realAuthStatus === 2">
              工作人员将尽快完成人工复核，请留意站内信通知
            </template>
            <template v-else>
              首次完成实名认证即赠 <b>{{ info.rewardBeans || 100 }}</b> 不可提现掼豆（终身限领一次）
            </template>
          </div>
        </div>
      </div>
    </div>

    <!-- 已实名凭证卡片 -->
    <van-cell-group v-if="info.realAuthStatus === 1" inset style="margin-top:12px">
      <van-cell title="认证姓名" :value="info.realName || '-'" />
      <van-cell title="证件号码（脱敏）" :value="info.idCardMask || '-'" />
      <van-cell title="出生年份" :value="info.birthYear ? info.birthYear + ' 年' : '-'" />
      <van-cell title="年龄分级">
        <template #value>
          <van-tag :type="info.isMinor === 2 ? 'danger' : info.isMinor === 1 ? 'warning' : 'success'">
            {{ info.isMinor === 2 ? `未满${info.blockUnderAge}岁 · 限制消费` : info.isMinor === 1 ? '青少年(16-17岁)' : '成人(≥18岁)' }}
          </van-tag>
        </template>
      </van-cell>
      <van-cell title="认证时间" :value="info.realAuthTime ? info.realAuthTime.replace('T', ' ').slice(0, 16) : '-'" />
      <van-cell title="首次实名奖励" :value="info.rewarded ? `已发放 ${info.rewardBeans || 100} 掼豆` : '—'" />
    </van-cell-group>

    <!-- 审核中 -->
    <van-cell-group v-else-if="info.realAuthStatus === 2 && info.latest" inset style="margin-top:12px">
      <van-cell title="提交姓名" :value="info.latest.realName" />
      <van-cell title="脱敏证件" :value="info.latest.idCardMask" />
      <van-cell title="提交时间" :value="(info.latest.createTime || '').replace('T', ' ').slice(0, 16)" />
      <van-cell title="当前状态"><template #value><van-tag type="warning">人工复核中</van-tag></template></van-cell>
    </van-cell-group>

    <!-- 未实名 / 驳回重提表单 -->
    <template v-else>
      <div v-if="info.latest?.status === 2" class="rej-tip">
        <van-icon name="warning-o" /> 上次申请被驳回：{{ info.latest.auditRemark || '信息核验未通过' }}，请核对后重新提交。
      </div>
      <van-form @submit="onSubmit" style="margin-top:12px">
        <van-cell-group inset>
          <van-field v-model="form.realName" label="真实姓名" placeholder="请输入 2~20 位中文姓名" maxlength="20" clearable required />
          <van-field v-model="form.idCard" label="身份证号" placeholder="18 位二代居民身份证号" maxlength="18" clearable required @update:model-value="v => (form.idCard = v.toUpperCase().replace(/[^0-9X]/g, ''))" />
        </van-cell-group>
        <div v-if="idHint" class="id-hint" :class="{ ok: idValid }">
          <van-icon :name="idValid ? 'passed' : 'info-o'" /> {{ idHint }}
        </div>
        <div class="agree">
          <van-checkbox v-model="agreed" icon-size="16" checked-color="#c81e1e">
            我已阅读并同意仅将实名信息用于身份防刷、未成年人保护与赛事等级建档（系统仅存 SHA-256 摘要与脱敏号，绝不存储明文），查看
            <span class="link" @click.stop="$router.push('/mine/compliance')">《隐私与退款说明》</span>
          </van-checkbox>
        </div>
        <div style="padding:14px 16px">
          <van-button round block type="primary" color="linear-gradient(135deg,#c81e1e,#991b1b)" native-type="submit" :loading="submitting" :disabled="!agreed">
            {{ info.autoApprove ? `立即核验并领取 ${info.rewardBeans || 100} 掼豆` : '提交实名认证审核' }}
          </van-button>
        </div>
      </van-form>
    </template>

    <div class="section-title">实名与安全保障</div>
    <div class="card card-pad tips">
      <div><b>1. 零明文加密脱敏</b>：身份证号核验后立即单向 SHA-256 哈希去重，数据库仅保存脱敏号（如 <code>500106********1234</code>），杜绝信息泄露。</div>
      <div><b>2. 未成年人保护</b>：依据国家法规与平台自律规范，已实名且未满 <b>{{ info.blockUnderAge || 16 }} 周岁</b> 用户自动禁止付费消费。</div>
      <div><b>3. 渐进式实名</b>：日常浏览与刷题免实名；领取实名 100 豆、参与正式备案赛、申报 <b>GB-GP 18级</b> 等级认证需实名。</div>
      <div><b>4. 不可提现声明</b>：赠送掼豆仅限平台内规则场景抵扣与兑换，不可提现、不可转让。</div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { showSuccessToast, showToast } from 'vant'
import { get, post } from '@/api/request'
import { useUserStore } from '@/store/user'
import NavBar from '@/components/NavBar.vue'

const W = [7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2]
const C = ['1', '0', 'X', '9', '8', '7', '6', '5', '4', '3', '2']

const user = useUserStore()
const info = ref({ realAuthStatus: 0, rewardBeans: 100, autoApprove: true, blockUnderAge: 16 })
const form = reactive({ realName: '', idCard: '' })
const agreed = ref(true)
const submitting = ref(false)

const idValid = computed(() => {
  const s = form.idCard.trim().toUpperCase()
  if (!/^[1-9]\d{5}(19|20)\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])\d{3}[0-9X]$/.test(s)) return false
  let sum = 0
  for (let i = 0; i < 17; i++) sum += Number(s[i]) * W[i]
  return s[17] === C[sum % 11]
})
const idHint = computed(() => {
  const s = form.idCard.trim()
  if (!s) return ''
  if (s.length < 18) return `已输入 ${s.length}/18 位`
  if (!idValid.value) return '身份证号校验位不正确（GB 11643-1999），请核对'
  const y = Number(s.slice(6, 10)), m = s.slice(10, 12), d = s.slice(12, 14)
  const age = new Date().getFullYear() - y
  return `校验位通过 · 出生日期 ${y}-${m}-${d}${age < (info.value.blockUnderAge || 16) ? '（将触发未成年人消费保护）' : ''}`
})

async function load() {
  const r = await get('/app/compliance/real-auth')
  if (r.data) info.value = r.data
}

async function onSubmit() {
  if (!/^[\u4e00-\u9fa5·]{2,20}$/.test(form.realName.trim())) return showToast('请输入 2~20 位中文真实姓名')
  if (!idValid.value) return showToast('请输入合法的 18 位二代居民身份证号')
  submitting.value = true
  try {
    const r = await post('/app/compliance/real-auth', { realName: form.realName.trim(), idCard: form.idCard.trim().toUpperCase() })
    showSuccessToast(r.msg || '提交成功')
    form.idCard = ''
    await Promise.all([load(), user.load()])
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.hero { margin: 12px 16px 0; border-radius: 16px; padding: 18px 16px; color: #fff; background: linear-gradient(135deg, #b91c1c, #7f1d1d); }
.hero.st-1 { background: linear-gradient(135deg, #15803d, #166534); }
.hero.st-2 { background: linear-gradient(135deg, #d97706, #92400e); }
.h-row { display: flex; align-items: center; gap: 12px; }
.ht { font-size: 17px; font-weight: 800; }
.hs { font-size: 12.5px; opacity: .92; margin-top: 3px; line-height: 1.45; }
.rej-tip { margin: 12px 16px 0; padding: 10px 12px; border-radius: 10px; background: #fef2f2; color: #b91c1c; font-size: 12.5px; line-height: 1.5; }
.id-hint { padding: 8px 20px 0; font-size: 12px; color: #dc2626; display: flex; align-items: center; gap: 4px; }
.id-hint.ok { color: #16a34a; }
.agree { padding: 12px 20px 0; font-size: 12px; color: var(--ios-text-2); line-height: 1.5; }
.link { color: #c81e1e; font-weight: 600; }
.tips { display: flex; flex-direction: column; gap: 8px; font-size: 12.5px; color: var(--ios-text-2); line-height: 1.6; }
</style>
