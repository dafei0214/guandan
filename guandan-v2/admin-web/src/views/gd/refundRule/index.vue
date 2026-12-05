<template>
  <div class="comp-wrap">
    <el-card shadow="never" class="sw-card">
      <template #header>
        <div class="sw-hd">
          <div>
            <b>小程序首次提审灰度 & 合规控制台</b>
            <el-tag :type="sw['mp.audit.mode'] ? 'warning' : 'success'" size="small" style="margin-left:8px">
              {{ sw['mp.audit.mode'] ? '提审精简模式（仅约局/赛事/会员）' : '全量生态模式' }}
            </el-tag>
          </div>
          <el-button type="primary" size="small" :loading="saving" @click="saveSwitches">保存开关配置</el-button>
        </div>
      </template>

      <el-alert
        v-if="sw['mp.audit.mode']"
        type="warning"
        show-icon
        :closable="false"
        style="margin-bottom:12px"
        title="已开启「小程序首审灰度模式」：移动端将自动隐藏论坛、IM、商城、推广代理与陪打入口，仅保留约局/赛事报名/会员核心闭环，过审后关闭即可秒恢复。"
      />

      <el-form :model="sw" label-width="148px" size="small">
        <el-row :gutter="16">
          <el-col :xs="24" :md="8">
            <el-form-item label="首审灰度模式">
              <el-switch v-model="sw['mp.audit.mode']" active-text="开启" inactive-text="关闭" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="默认展示城市">
              <el-input v-model="sw['gd.app.defaultCity']" placeholder="重庆市" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="等级主标准">
              <el-select v-model="sw['gd.rank.standard']" style="width:100%">
                <el-option label="GB-GP 18级双轨（已拍板主标准）" value="GB-GP-18" />
                <el-option label="SPX 002 1~9段（团体标准映射）" value="SPX-9" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">细粒度模块开关（关闭首审模式后生效）</el-divider>
        <el-row :gutter="12">
          <el-col :xs="12" :sm="8" :md="4"><el-form-item label="掼蛋论坛" label-width="82px"><el-switch v-model="sw['mp.module.forum.enabled']" :disabled="sw['mp.audit.mode']" /></el-form-item></el-col>
          <el-col :xs="12" :sm="8" :md="5"><el-form-item label="私信群组IM" label-width="92px"><el-switch v-model="sw['mp.module.im.enabled']" :disabled="sw['mp.audit.mode']" /></el-form-item></el-col>
          <el-col :xs="12" :sm="8" :md="5"><el-form-item label="自营商城" label-width="82px"><el-switch v-model="sw['mp.module.shop.enabled']" :disabled="sw['mp.audit.mode']" /></el-form-item></el-col>
          <el-col :xs="12" :sm="8" :md="5"><el-form-item label="推广代理" label-width="82px"><el-switch v-model="sw['mp.module.promo.enabled']" :disabled="sw['mp.audit.mode']" /></el-form-item></el-col>
          <el-col :xs="12" :sm="8" :md="5"><el-form-item label="陪打预约" label-width="82px"><el-switch v-model="sw['mp.module.coach.enabled']" :disabled="sw['mp.audit.mode']" /></el-form-item></el-col>
        </el-row>

        <el-divider content-position="left">渐进式实名与未成年人消费保护</el-divider>
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12" :md="6">
            <el-form-item label="自动核验(校验码)">
              <el-switch v-model="sw['gd.auth.realname.autoApprove']" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="6">
            <el-form-item label="消费前强制实名">
              <el-switch v-model="sw['gd.auth.realname.enforceConsume']" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="6">
            <el-form-item label="首次实名赠豆">
              <el-input-number v-model="sw['gd.auth.realname.rewardBeans']" :min="0" :max="1000" :step="10" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="6">
            <el-form-item label="限消年龄(未满)">
              <el-input-number v-model="sw['gd.auth.minor.blockUnderAge']" :min="12" :max="18" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="统一合规边界声明">
          <el-input v-model="sw['gd.compliance.boundary']" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
    </el-card>

    <CrudPage ref="crud" :config="config" />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { get, post } from '@/api/request'

const crud = ref()
const saving = ref(false)
const sw = reactive({
  'mp.audit.mode': false,
  'mp.module.forum.enabled': true,
  'mp.module.im.enabled': true,
  'mp.module.shop.enabled': true,
  'mp.module.promo.enabled': true,
  'mp.module.coach.enabled': true,
  'gd.auth.realname.autoApprove': true,
  'gd.auth.realname.enforceConsume': false,
  'gd.auth.realname.rewardBeans': 100,
  'gd.auth.minor.blockUnderAge': 16,
  'gd.app.defaultCity': '重庆市',
  'gd.rank.standard': 'GB-GP-18',
  'gd.compliance.boundary': ''
})

async function loadSwitches() {
  const r = await get('/admin/gd/refundRule/switches')
  if (r.data) Object.assign(sw, r.data)
}

async function saveSwitches() {
  saving.value = true
  try {
    const r = await post('/admin/gd/refundRule/switches', { ...sw })
    if (r.data) Object.assign(sw, r.data)
    ElMessage.success(r.msg || '开关已保存并实时生效')
  } finally {
    saving.value = false
  }
}

const config = {
  title: '预收款退款规则模板',
  api: '/admin/gd/refundRule',
  perm: 'gd:refundRule',
  nameField: 'bizName',
  help: '统一维护赛事报名、约局、订桌、会员卡、课程考级、自营商城的预收款退款时限与到账说明，移动端收银台与详情页自动读取展示，满足小程序审核与消保合规要求。',
  search: [
    { prop: 'bizType', label: '业务编码' },
    { prop: 'bizName', label: '业务名称' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }
  ],
  columns: [
    { prop: 'bizType', label: '编码', minWidth: 82 },
    { prop: 'bizName', label: '业务名称', link: true, minWidth: 132 },
    { prop: 'freeHoursBefore', label: '免费退(h)', minWidth: 86 },
    { prop: 'partialHoursBefore', label: '部分退(h)', minWidth: 86 },
    { prop: 'partialRate', label: '部分退(%)', minWidth: 86 },
    { prop: 'arrivalDesc', label: '到账时效', minWidth: 180, showOverflowTooltip: true },
    { prop: 'summaryLine', label: '收银台摘要', minWidth: 220, showOverflowTooltip: true },
    { prop: 'sort', label: '排序', minWidth: 58 },
    { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 74 }
  ],
  form: [
    { prop: 'bizType', label: '业务编码(英文)', required: true, placeholder: 'EVENT/MATCH/TABLE/CARD/COURSE/SHOP' },
    { prop: 'bizName', label: '业务名称', required: true },
    { prop: 'freeHoursBefore', label: '免费退时限(小时)', type: 'number', min: 0, required: true },
    { prop: 'partialHoursBefore', label: '部分退截止(小时)', type: 'number', min: 0, required: true },
    { prop: 'partialRate', label: '部分退比例(%)', type: 'number', min: 0, max: 100, required: true },
    { prop: 'arrivalDesc', label: '到账时效说明', required: true },
    { prop: 'beanRevertTip', label: '掼豆同步处理说明', required: true },
    { prop: 'summaryLine', label: '收银台一句话提示', required: true },
    { prop: 'ruleText', label: '完整退款条款', type: 'textarea', rows: 5, required: true },
    { prop: 'sort', label: '排序', type: 'number' },
    { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' }
  ],
  defaults: { freeHoursBefore: 24, partialHoursBefore: 2, partialRate: 50, sort: 0, status: 0 }
}

onMounted(loadSwitches)
</script>

<style scoped>
.comp-wrap { display: flex; flex-direction: column; gap: 12px; }
.sw-card { border-radius: 10px; }
.sw-hd { display: flex; align-items: center; justify-content: space-between; }
</style>
