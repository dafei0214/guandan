<template>
  <div class="page no-tab">
    <NavBar title="申请成为代理" />
    <div class="banner">
      <div class="bt">零入门费 · 两级城市推广合伙人</div>
      <div class="bs">依托本地牌友社群、茶社与合作门店推广，按真实注册与有效消费获 <b>掼豆</b> 奖励，不可提现、严格两级封顶。</div>
    </div>

    <div class="segment" style="margin-bottom:12px">
      <div :class="{ on: form.applyLevel === 2 }" @click="form.applyLevel = 2">二级区县 / 推广员</div>
      <div :class="{ on: form.applyLevel === 1 }" @click="form.applyLevel = 1">一级城市代理（独家）</div>
    </div>

    <van-form @submit="submit">
      <van-cell-group inset>
        <van-field v-model="form.realName" label="联系人" placeholder="请输入真实姓名" maxlength="20" :rules="[{ required: true, message: '请输入联系人' }]" />
        <van-field v-model="form.phone" label="联系电话" type="tel" maxlength="11" placeholder="11位手机号" :rules="[{ pattern: /^1\d{10}$/, message: '请输入正确的手机号' }]" />
        <van-cell v-if="form.applyLevel === 2" title="挂靠一级代理" is-link :value="pickedL1Text" @click="showL1 = true" />
        <van-field v-model="form.province" label="省份" placeholder="如：江苏省 / 重庆市" maxlength="20" />
        <van-field v-model="form.city" label="申请城市" placeholder="如：无锡市" maxlength="20" :readonly="form.applyLevel === 2 && !!form.parentAgentId" :rules="[{ required: true, message: '请填写申请城市' }]" />
        <van-field v-if="form.applyLevel === 2" v-model="form.district" label="负责区县" placeholder="选填，留空为不分区推广员" maxlength="20" />
        <van-field v-model="form.intro" label="意向说明" type="textarea" rows="3" maxlength="400" placeholder="简述您的社群/门店/赛事组织资源及推广计划" />
      </van-cell-group>
      <div style="padding:16px">
        <van-button round block type="primary" native-type="submit" :loading="busy">提交免费入驻申请</van-button>
      </div>
    </van-form>

    <template v-if="applies.length">
      <div class="section-title">我的申请记录</div>
      <div v-for="a in applies" :key="a.id" class="card card-pad ac">
        <div class="ar">
          <b>{{ a.applyLevel === 1 ? '一级城市代理' : '二级区县/推广员' }} · {{ a.city }}{{ a.district ? '·' + a.district : '' }}</b>
          <span class="chip" :class="ST[a.auditStatus]?.[1]">{{ ST[a.auditStatus]?.[0] }}</span>
        </div>
        <div class="footnote">提交时间：{{ fmt(a.createTime, 'YYYY-MM-DD HH:mm') }}<template v-if="a.applyLevel === 2 && a.parentAgentId"> · 一级初审：{{ ['待初审', '已同意', '已拒绝'][a.l1Status] }}</template></div>
        <div v-if="a.auditRemark" class="caption">审核意见：{{ a.auditRemark }}</div>
      </div>
    </template>

    <van-action-sheet v-model:show="showL1" :actions="l1Actions" cancel-text="取消" @select="onPickL1" />
  </div>
</template>
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import { fmt } from '@/utils'
import { useUserStore } from '@/store/user'
import NavBar from '@/components/NavBar.vue'

const user = useUserStore()
const ST = { 0: ['待审核', 'orange'], 1: ['已通过', 'green'], 2: ['已驳回', 'gray'] }
const form = reactive({ applyLevel: 2, realName: '', phone: '', province: '', city: '', district: '', parentAgentId: null, intro: '' })
const l1List = ref([]), applies = ref([]), showL1 = ref(false), busy = ref(false)

const l1Actions = computed(() => [
  { name: '暂不挂靠（平台直属审核）', id: null, city: '' },
  ...l1List.value.map(x => ({ name: `${x.city} · ${x.name}`, id: x.id, city: x.city }))
])
const pickedL1Text = computed(() => {
  const f = l1List.value.find(x => x.id === form.parentAgentId)
  return f ? `${f.city} · ${f.name}` : '选填（选择同城一级代理）'
})
function onPickL1(a) {
  form.parentAgentId = a.id
  if (a.city) form.city = a.city
  showL1.value = false
}

async function load() {
  const [cr, ar] = await Promise.all([get('/app/promo/agent/l1-cities'), get('/app/promo/agent/applies')])
  l1List.value = cr.data || []
  applies.value = ar.data || []
  if (user.member) {
    if (!form.phone) form.phone = user.member.phone || ''
    if (!form.realName) form.realName = user.member.realName || ''
    if (!form.city) form.city = user.member.city || ''
  }
}

async function submit() {
  busy.value = true
  try {
    const r = await post('/app/promo/agent/apply', { ...form })
    showSuccessToast(r.msg || '申请已提交')
    load()
  } finally { busy.value = false }
}
onMounted(load)
</script>
<style scoped>
.banner { margin: 10px 16px 14px; border-radius: 16px; padding: 16px; color: #fff; background: linear-gradient(135deg,#2c2c2e,#48484a); }
.bt { font-size: 17px; font-weight: 700; color: #f5d9a8; margin-bottom: 4px; }
.bs { font-size: 12px; opacity: .9; line-height: 1.6; }
.ac { display: flex; flex-direction: column; gap: 4px; }
.ar { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
</style>
