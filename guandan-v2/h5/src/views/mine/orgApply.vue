<template>
  <div class="page no-tab">
    <NavBar title="俱乐部 / 门店入驻" />
    <div class="banner-tip">
      <b>官方认证俱乐部与连锁门店</b>
      <div>入驻后可挂载多家合作基地、发布专属积分赛事、沉淀组织成员排行。</div>
    </div>

    <div class="section-title">提交入驻申请</div>
    <van-form @submit="submit">
      <van-cell-group inset>
        <van-field name="orgType" label="组织类型">
          <template #input>
            <van-radio-group v-model="form.orgType" direction="horizontal">
              <van-radio :name="1">竞技俱乐部</van-radio>
              <van-radio :name="2">连锁门店</van-radio>
            </van-radio-group>
          </template>
        </van-field>
        <van-field v-model="form.name" label="组织名称" required maxlength="30" placeholder="如：金陵先锋掼蛋俱乐部" :rules="[{ required: true, message: '请填写组织名称' }]" />
        <van-field v-model="form.city" label="所在城市" required maxlength="20" placeholder="如：南京" :rules="[{ required: true, message: '请填写城市' }]" />
        <van-field v-model="form.address" label="总部地址" maxlength="80" placeholder="街道门牌或常驻基地地址" />
        <van-field v-model="form.contact" label="负责人" required maxlength="20" placeholder="联系人姓名" :rules="[{ required: true, message: '请填写负责人' }]" />
        <van-field v-model="form.phone" label="联系电话" required type="tel" maxlength="11" placeholder="用于审核回访" :rules="[{ required: true, message: '请填写联系电话' }]" />
        <van-field v-model="form.intro" label="组织简介" type="textarea" rows="3" maxlength="200" show-word-limit placeholder="介绍成员规模、办赛经验、活动频次等" />
      </van-cell-group>
      <div style="padding: 16px">
        <van-button round block type="primary" native-type="submit" :loading="saving">提交入驻申请</van-button>
      </div>
    </van-form>

    <div class="section-title">我的申请进度</div>
    <div v-if="applies.length" class="card">
      <div v-for="a in applies" :key="a.id" class="app-row">
        <div class="top">
          <b>{{ a.name }}</b>
          <span class="chip" :class="AUDIT[a.auditStatus]?.[1]">{{ AUDIT[a.auditStatus]?.[0] }}</span>
        </div>
        <div class="caption">{{ a.orgType === 1 ? '竞技俱乐部' : '连锁门店' }} · {{ a.city }} · {{ a.phone }}</div>
        <div v-if="a.auditRemark" class="footnote" style="margin-top:4px">审核意见：{{ a.auditRemark }}</div>
        <div class="footnote" style="margin-top:2px">提交时间：{{ fmt(a.createTime) }}</div>
      </div>
    </div>
    <van-empty v-else image-size="72" description="暂未提交过组织入驻申请" />
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import { fmt } from '@/utils'
import NavBar from '@/components/NavBar.vue'

const AUDIT = { 0: ['待审核', 'orange'], 1: ['已通过', 'green'], 2: ['已驳回', 'red'] }
const form = reactive({ orgType: 1, name: '', city: '南京', address: '', contact: '', phone: '', intro: '' })
const applies = ref([]), saving = ref(false)

async function load() { applies.value = (await get('/app/v25/my/org-applies')).data || [] }

async function submit() {
  saving.value = true
  try {
    const r = await post('/app/v25/orgs/apply', { ...form })
    showSuccessToast(r.msg)
    Object.assign(form, { name: '', address: '', intro: '' })
    await load()
  } finally { saving.value = false }
}

onMounted(load)
</script>
<style scoped>
.banner-tip {
  margin: 12px 16px 0; padding: 14px 16px; border-radius: 14px;
  background: linear-gradient(135deg, #2c2c2e, #1c1c1e); color: #f5d9a8;
}
.banner-tip b { font-size: 16px; display: block; margin-bottom: 4px; }
.banner-tip div { font-size: 12px; opacity: .88; line-height: 1.5; }
.app-row { padding: 13px 16px; position: relative; }
.app-row + .app-row::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
</style>
