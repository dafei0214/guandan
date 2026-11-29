<template>
  <div class="h5-container">
    <van-nav-bar title="合作基地入驻申请" left-arrow @click-left="router.back()" />

    <div style="padding: 12px 14px 32px">
      <div class="ios-card" style="margin-bottom: 12px; font-size: 12px; color: var(--ios-secondary); line-height: 1.6">
        🏛 欢迎全国线下茶社、智力运动馆、校友俱乐部入驻「智弈掼蛋」官方合作基地，审核通过后自动上线首页推荐并接入 211/985 基地核销体系。
      </div>

      <van-cell-group inset>
        <van-field v-model="form.baseName" label="基地名称" required placeholder="如：南京玄武智弈俱乐部" />
        <van-field v-model="form.city" label="所在城市" required placeholder="如：南京市" />
        <van-field v-model="form.address" label="详细地址" required placeholder="请输入详细街道门牌" />
        <van-field v-model="form.contactName" label="负责人" required placeholder="联系人姓名" />
        <van-field v-model="form.contactPhone" label="联系电话" required placeholder="手机或座机号" />
        <van-field v-model.number="form.tableCount" type="digit" label="赛桌数量" placeholder="如：16" />
        <van-field label="场地资质照">
          <template #input>
            <van-uploader :after-read="onUpload" :max-count="1" v-model="fileList" />
          </template>
        </van-field>
        <van-field v-model="form.intro" label="基地介绍" type="textarea" rows="3" placeholder="介绍场地环境与绿色智力竞技合规承诺" />
      </van-cell-group>

      <button class="ios-btn-primary" style="margin-top: 14px" :disabled="submitting" @click="submit">
        {{ submitting ? '正在提交...' : '提交基地入驻资料' }}
      </button>

      <div class="ios-section-title" v-if="applies.length"><span>我的入驻审核进度</span></div>
      <div v-for="a in applies" :key="a.id" class="ios-card" style="margin-bottom: 10px">
        <div style="display: flex; justify-content: space-between; align-items: center">
          <b>{{ a.baseName }}</b>
          <span class="ios-pill" :class="a.auditStatus === 1 ? 'green' : (a.auditStatus === 2 ? 'orange' : 'blue')">
            {{ a.auditStatus === 0 ? '待审核' : (a.auditStatus === 1 ? '审核通过' : '已驳回') }}
          </span>
        </div>
        <div style="font-size: 12px; color: var(--ios-secondary); margin-top: 5px">{{ a.city }} · {{ a.address }}</div>
        <div v-if="a.auditRemark" style="font-size: 12px; color: var(--ios-blue); margin-top: 4px">审核意见：{{ a.auditRemark }}</div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showSuccessToast, showToast } from 'vant'
import request from '@/utils/request'

const router = useRouter()
const submitting = ref(false)
const applies = ref<any[]>([])
const fileList = ref<any[]>([])

const form = reactive({
  baseName: '',
  city: '南京市',
  address: '',
  longitude: 118.796877,
  latitude: 32.060255,
  contactName: '',
  contactPhone: '',
  tableCount: 14,
  licenseUrl: '',
  intro: '严格遵守绿色智力竞技运营规范，环境优雅，欢迎牌友切磋。'
})

async function onUpload(file: any) {
  const fd = new FormData()
  fd.append('file', file.file)
  fd.append('folder', 'base-license')
  const res: any = await request.post('/files/upload', fd)
  form.licenseUrl = res.data?.url || ''
  showSuccessToast('资质图片已上传')
}

async function loadMyApplies() {
  const res: any = await request.get('/h5/my/base-applies')
  applies.value = res.data || []
}

async function submit() {
  if (!form.baseName || !form.address || !form.contactPhone) {
    showToast('请填写完整的基地名称、地址和联系电话')
    return
  }
  submitting.value = true
  try {
    const res: any = await request.post('/biz/base-applies', form)
    showSuccessToast(res.message || '提交成功')
    form.baseName = ''
    form.address = ''
    loadMyApplies()
  } finally {
    submitting.value = false
  }
}

onMounted(loadMyApplies)
</script>
