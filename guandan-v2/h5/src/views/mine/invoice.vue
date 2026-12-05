<template>
  <div class="page no-tab">
    <NavBar title="电子发票申请" />
    <van-form @submit="submit" style="margin-top:12px">
      <van-cell-group inset>
        <van-cell title="抬头类型">
          <template #value>
            <van-radio-group v-model="form.titleType" direction="horizontal">
              <van-radio :name="1" checked-color="#c81e1e">个人</van-radio>
              <van-radio :name="2" checked-color="#c81e1e">企业/单位</van-radio>
            </van-radio-group>
          </template>
        </van-cell>
        <van-field v-model="form.invoiceTitle" label="发票抬头" placeholder="请输入姓名或企业全称" required />
        <van-field v-if="form.titleType === 2" v-model="form.taxNo" label="纳税人税号" placeholder="15~20 位统一社会信用代码" required />
        <van-field v-model="form.amount" type="number" label="开票金额(元)" placeholder="如 211.00" required />
        <van-field v-model="form.email" label="接收邮箱" placeholder="用于接收电子发票 PDF" required />
        <van-field v-model="form.orderNos" label="关联单号" placeholder="选填，可填多个订单号" />
      </van-cell-group>
      <div style="padding:14px 16px">
        <van-button round block type="primary" native-type="submit" :loading="saving">提交开票申请</van-button>
      </div>
    </van-form>
    <div class="section-title">我的开票记录</div>
    <div v-if="list.length" class="card">
      <div v-for="x in list" :key="x.id" class="row">
        <div class="rt"><b>{{ x.invoiceTitle }}</b><van-tag :type="x.status === 1 ? 'success' : x.status === 2 ? 'danger' : 'warning'">{{ ['待开票','已开票','已驳回'][x.status] }}</van-tag></div>
        <div class="footnote">{{ x.applyNo }} · ¥{{ Number(x.amount).toFixed(2) }} · {{ x.email }}</div>
        <div v-if="x.invoiceNo" class="footnote" style="color:#16a34a;display:flex;align-items:center;gap:6px">
          <span>发票号：{{ x.invoiceNo }}</span>
          <span style="text-decoration:underline;cursor:pointer" @click="copyNo(x.invoiceNo)">复制</span>
        </div>
        <div v-if="x.status === 2 && x.auditRemark" class="footnote" style="color:#dc2626">原因：{{ x.auditRemark }}</div>
      </div>
    </div>
    <van-empty v-else description="暂无开票记录" :image-size="68" />
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { showFailToast, showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import NavBar from '@/components/NavBar.vue'

const form = reactive({ titleType: 2, invoiceTitle: '', taxNo: '', amount: '', email: '', orderNos: '' })
const list = ref([]), saving = ref(false)
async function load() { list.value = (await get('/app/ops/invoices/my')).data || [] }
async function submit() {
  if (!form.invoiceTitle.trim()) return showFailToast('请填写发票抬头')
  if (form.titleType === 2 && form.taxNo.trim().length < 15) return showFailToast('请填写 15~20 位纳税人税号')
  if (!(Number(form.amount) > 0)) return showFailToast('请填写大于 0 的开票金额')
  saving.value = true
  try {
    await post('/app/ops/invoices', { ...form, amount: Number(form.amount) })
    showSuccessToast('开票申请已提交'); form.amount = ''; form.orderNos = ''; load()
  } finally { saving.value = false }
}
async function copyNo(txt) {
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(txt)
    } else {
      const ta = document.createElement('textarea'); ta.value = txt; ta.style.position = 'fixed'; ta.style.opacity = '0'
      document.body.appendChild(ta); ta.select(); const ok = document.execCommand('copy'); document.body.removeChild(ta)
      if (!ok) throw new Error('copy-failed')
    }
    showSuccessToast('发票号已复制')
  } catch { showFailToast('复制失败，请长按手动复制') }
}
onMounted(load)
</script>
<style scoped>
.row { padding: 12px 16px; position: relative; }
.row + .row::before { content: ''; position: absolute; top: 0; left: 16px; right: 16px; border-top: .5px solid var(--ios-sep); }
.rt { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
</style>
