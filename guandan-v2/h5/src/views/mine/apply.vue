<template>
  <div class="page no-tab">
    <NavBar />
    <template v-if="applies.length">
      <div class="section-title">我的申请</div>
      <div v-for="a in applies" :key="a.id" class="card card-pad">
        <div class="r1"><b class="ellipsis">{{ a.baseName }}</b><span class="chip" :class="AUD[a.status]">{{ dictLabel(dict, 'gd_audit_status', a.status) }}</span></div>
        <div class="footnote">提交于 {{ fmt(a.createTime) }}<span v-if="a.auditTime"> · 审核于 {{ fmt(a.auditTime) }}</span></div>
        <div v-if="a.auditRemark" class="caption" style="margin-top:6px">审核意见：{{ a.auditRemark }}</div>
      </div>
    </template>
    <template v-if="!pending">
      <div class="section-title">申请入驻</div>
      <p class="caption intro">合作基地可在平台展示、承接约局与赛事，并为会员提供扫码核销服务。</p>
      <van-form @submit="submit">
        <van-cell-group inset>
          <van-field v-model="f.baseName" label="基地名称" placeholder="如：xx掼蛋俱乐部" maxlength="40" required :rules="[{ required: true, message: '请填写基地名称' }]" />
          <van-field v-model="f.contact" label="联系人" maxlength="20" required :rules="[{ required: true, message: '请填写联系人' }]" />
          <van-field v-model="f.phone" label="联系电话" type="tel" maxlength="11" required :rules="[{ pattern: /^1\d{10}$/, message: '请填写正确手机号' }]" />
          <van-field v-model="f.city" label="所在城市" maxlength="20" placeholder="如：南京" />
          <van-field v-model="f.address" label="详细地址" type="textarea" rows="1" autosize maxlength="100" required :rules="[{ required: true, message: '请填写详细地址' }]">
            <template #button><van-button size="mini" round @click="locate">定位</van-button></template>
          </van-field>
          <van-field v-model.number="f.tableCount" label="牌桌数" type="digit" maxlength="3" />
          <van-field v-model="f.businessHours" label="营业时间" placeholder="如：10:00-24:00" maxlength="30" />
          <van-field v-model="f.intro" label="基地介绍" type="textarea" rows="3" autosize maxlength="500" show-word-limit placeholder="环境、设施、特色等" />
        </van-cell-group>
        <div class="section-title" style="font-size:15px">营业执照</div>
        <div class="card card-pad"><van-uploader v-model="license" :max-count="1" :after-read="upload" /></div>
        <div class="section-title" style="font-size:15px">门店照片（最多 6 张）</div>
        <div class="card card-pad"><van-uploader v-model="photos" :max-count="6" multiple :after-read="upload" /></div>
        <p v-if="f.longitude" class="footnote" style="margin:0 32px">已获取定位：{{ f.longitude }}, {{ f.latitude }}</p>
        <div style="padding:16px"><van-button round block type="primary" native-type="submit" :loading="loading">提交申请</van-button></div>
      </van-form>
    </template>
    <p v-else class="footnote" style="text-align:center;margin:20px">您的申请正在审核中，审核结果将通过消息通知您。</p>
  </div>
</template>
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { showSuccessToast, showToast } from 'vant'
import service, { get, post } from '@/api/request'
import { fmt, getLocation, useDict, dictLabel } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const AUD = { 0: 'orange', 1: 'green', 2: 'red' }
const dict = useDict('gd_audit_status')
const applies = ref([]), license = ref([]), photos = ref([]), loading = ref(false)
const pending = computed(() => applies.value.some(a => a.status === 0))
const f = reactive({ baseName: '', contact: '', phone: '', city: '', address: '', tableCount: null, businessHours: '', intro: '', longitude: null, latitude: null })
async function upload(items) {
  for (const it of [].concat(items)) {
    it.status = 'uploading'; it.message = '上传中'
    try {
      const fd = new FormData(); fd.append('file', it.file)
      const r = await service.post('/common/upload', fd)
      it.url = r.data.url; it.status = 'done'
    } catch { it.status = 'failed'; it.message = '上传失败' }
  }
}
async function locate() {
  const l = await getLocation()
  if (!l) return showToast('无法获取定位，请手动填写地址')
  f.longitude = l.lng.toFixed(6); f.latitude = l.lat.toFixed(6); showToast('定位成功')
}
async function submit() {
  loading.value = true
  try {
    const urls = l => l.value.filter(i => i.url).map(i => i.url).join(',')
    const r = await post('/app/mine/baseApply', { ...f, licenseImg: urls(license), photos: urls(photos) })
    showSuccessToast({ message: r.msg, wordBreak: "break-word" }); load()
  } finally { loading.value = false }
}
async function load() { applies.value = (await get('/app/mine/baseApply')).data }
onMounted(load)
</script>
<style scoped>
.r1 { display: flex; justify-content: space-between; align-items: center; gap: 8px; margin-bottom: 4px; }
.intro { margin: -4px 20px 12px; }
</style>
