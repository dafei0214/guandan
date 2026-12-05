<template>
  <div class="page no-tab">
    <NavBar title="投诉与封号申诉" />
    <div class="sla-tip">
      <van-icon name="service-o" size="18" />
      <span>承诺 <b>24 小时内首次响应</b>；账号封禁开放 <b>7 日申诉</b>，由不同岗位人员审裁分离处理。</span>
    </div>
    <van-form @submit="submit" style="margin-top:10px">
      <van-cell-group inset>
        <van-cell title="工单类型">
          <template #value>
            <select v-model="form.ticketType" class="sel">
              <option :value="1">赛场争议</option>
              <option :value="2">约局爽约</option>
              <option :value="3">门店服务</option>
              <option :value="4">封号申诉(7日内)</option>
            </select>
          </template>
        </van-cell>
        <van-field v-model="form.title" label="标题" placeholder="一句话概括问题" maxlength="100" required />
        <van-field v-model="form.content" type="textarea" rows="4" label="详细说明" placeholder="请描述时间、桌号/赛事及具体诉求（至少 6 字）" maxlength="500" show-word-limit required />
      </van-cell-group>
      <div style="padding:14px 16px">
        <van-button round block type="primary" native-type="submit" :loading="saving">提交工单</van-button>
      </div>
    </van-form>
    <div class="section-title">我的工单进度</div>
    <div v-if="list.length" class="card">
      <div v-for="x in list" :key="x.id" class="row">
        <div class="rt">
          <b>{{ x.title }}</b>
          <van-tag :type="['danger','warning','primary','success'][x.status]">{{ ['待受理','处理中','已裁定','已归档'][x.status] }}</van-tag>
        </div>
        <div class="footnote">{{ x.ticketNo }} · 24h截止 {{ String(x.slaDeadline || '').replace('T',' ').slice(0,16) }}</div>
        <div v-if="x.firstReplyNote" class="rep"><b>受理回复：</b>{{ x.firstReplyNote }}</div>
        <div v-if="x.rulingNote" class="rep ok"><b>裁定结果（{{ x.rulingAction }}）：</b>{{ x.rulingNote }}</div>
        <div v-if="x.status === 2" style="margin-top:8px;text-align:right">
          <van-button size="mini" round type="success" @click="confirm(x)">确认结果并归档</van-button>
        </div>
      </div>
    </div>
    <van-empty v-else description="暂无投诉或申诉记录" :image-size="68" />
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import NavBar from '@/components/NavBar.vue'

const form = reactive({ ticketType: 1, title: '', content: '' })
const list = ref([]), saving = ref(false)
async function load() { list.value = (await get('/app/ops/complaints/my')).data || [] }
async function submit() {
  saving.value = true
  try {
    const r = await post('/app/ops/complaints', { ...form })
    showSuccessToast(r.msg || '已受理'); form.title = ''; form.content = ''; load()
  } finally { saving.value = false }
}
async function confirm(x) {
  await post(`/app/ops/complaints/${x.id}/confirm`)
  showSuccessToast('已归档'); load()
}
onMounted(load)
</script>
<style scoped>
.sla-tip { margin: 12px 16px 0; padding: 10px 12px; border-radius: 12px; background: #fffbeb; color: #92400e; font-size: 12.5px; display: flex; gap: 8px; align-items: center; line-height: 1.45; }
.sel { border: 1px solid var(--ios-sep); border-radius: 6px; padding: 4px 8px; background: var(--ios-bg); font-size: 13px; }
.row { padding: 12px 16px; position: relative; }
.row + .row::before { content: ''; position: absolute; top: 0; left: 16px; right: 16px; border-top: .5px solid var(--ios-sep); }
.rt { display: flex; justify-content: space-between; align-items: center; gap: 8px; margin-bottom: 4px; }
.rep { margin-top: 6px; padding: 6px 8px; border-radius: 8px; background: var(--ios-bg); font-size: 12px; color: var(--ios-text-2); }
.rep.ok { background: #f0fdf4; color: #166534; }
</style>
