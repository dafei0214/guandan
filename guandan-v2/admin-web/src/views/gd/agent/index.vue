<template>
  <CrudPage ref="crud" :config="config">
    <template #form-parentAgentId="{ form }">
      <el-select v-model="form.parentAgentId" clearable filterable placeholder="二级代理选填（一级留空）" style="width:100%" :disabled="form.level === 1">
        <el-option v-for="o in l1Opts" :key="o.value" :label="o.label" :value="o.value" />
      </el-select>
    </template>
    <template #dialogs>
      <el-dialog v-model="qt.visible" title="代理解约与名下会员转移" width="480px" :close-on-click-modal="false">
        <el-form label-width="96px">
          <el-form-item label="解约代理"><b>{{ qt.row?.memberName }}（{{ qt.row?.city }}{{ qt.row?.district ? '·' + qt.row.district : '' }}）</b></el-form-item>
          <el-form-item label="会员转移">
            <el-radio-group v-model="qt.mode">
              <el-radio value="parent">转给上级一级代理</el-radio>
              <el-radio value="platform">转归平台管理</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="解约原因">
            <el-input v-model="qt.reason" type="textarea" :rows="3" maxlength="200" placeholder="请填写解约说明（历史已发奖励不受影响）" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="qt.visible = false">取消</el-button>
          <el-button type="danger" :loading="qt.busy" @click="doQuit">确认解约</el-button>
        </template>
      </el-dialog>
    </template>
  </CrudPage>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { get, post } from '@/api/request'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const l1Opts = ref([])
const qt = reactive({ visible: false, row: null, mode: 'parent', reason: '', busy: false })

async function loadL1() {
  try { l1Opts.value = (await get('/admin/gd/agent/l1-options')).data || [] } catch { l1Opts.value = [] }
}
async function doQuit() {
  qt.busy = true
  try {
    const r = await post(`/admin/gd/agent/${qt.row.id}/quit`, { mode: qt.mode, reason: qt.reason })
    ElMessage.success(r.msg || '解约完成')
    qt.visible = false
    crud.value.load()
    loadL1()
  } finally { qt.busy = false }
}
onMounted(loadL1)

const config = {
  title: '代理',
  api: '/admin/gd/agent',
  perm: 'gd:agent',
  nameField: 'memberName',
  noDelete: true,
  help: '严格两级封顶（一级城市代理 / 二级区县或推广员），无入门费。一级代理默认开启城市独家保护（参数 gd.agent.cityExclusive=1）。解约后自动按配置转移名下会员归属，历史奖励不受影响。',
  search: [
    { prop: 'level', label: '层级', type: 'dict', dict: 'gd_agent_level' },
    { prop: 'city', label: '城市' },
    { prop: 'district', label: '区县' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'gd_agent_status' },
    { prop: 'memberId', label: '会员', type: 'member' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 },
    { prop: 'memberName', label: '代理昵称', link: true, sortable: false, minWidth: 105 },
    { prop: 'phone', label: '手机号', sortable: false, minWidth: 118 },
    { prop: 'inviteCode', label: '推广码', sortable: false, minWidth: 92 },
    { prop: 'level', label: '层级', dict: 'gd_agent_level', minWidth: 120 },
    { prop: 'city', label: '城市', minWidth: 86 },
    { prop: 'district', label: '区县', minWidth: 86 },
    { prop: 'parentName', label: '上级代理', sortable: false, minWidth: 120 },
    { prop: 'teamCount', label: '名下会员', sortable: false, minWidth: 80 },
    { prop: 'monthBeans', label: '本月获豆', sortable: false, minWidth: 80 },
    { prop: 'status', label: '状态', dict: 'gd_agent_status', minWidth: 78 },
    { prop: 'signTime', label: '开通时间', minWidth: 150 }
  ],
  form: [
    { prop: 'memberId', label: '关联会员', type: 'member', required: true, lockOnEdit: true },
    { prop: 'level', label: '代理层级', type: 'dict', dict: 'gd_agent_level', required: true },
    { prop: 'parentAgentId', label: '上级一级代理', type: 'slot' },
    { prop: 'province', label: '省份', placeholder: '如：江苏省' },
    { prop: 'city', label: '城市', required: true, placeholder: '如：南京市' },
    { prop: 'district', label: '区县', placeholder: '二级选填，空为不分区推广员' },
    { prop: 'regionCode', label: '区域编码', placeholder: '如：320100' },
    { prop: 'status', label: '状态', type: 'radio', dict: 'gd_agent_status' },
    { prop: 'remark', label: '备注', type: 'textarea' }
  ],
  detail: [
    { prop: 'id', label: 'ID' }, { prop: 'memberName', label: '代理昵称' }, { prop: 'phone', label: '手机号' },
    { prop: 'inviteCode', label: '推广码' }, { prop: 'level', label: '层级', dict: 'gd_agent_level' },
    { prop: 'parentName', label: '上级一级代理' }, { prop: 'province', label: '省份' }, { prop: 'city', label: '城市' },
    { prop: 'district', label: '区县' }, { prop: 'regionCode', label: '区域编码' }, { prop: 'teamCount', label: '名下会员数' },
    { prop: 'monthBeans', label: '本月获豆' }, { prop: 'status', label: '状态', dict: 'gd_agent_status' },
    { prop: 'signTime', label: '开通时间' }, { prop: 'quitTime', label: '解约时间' }, { prop: 'remark', label: '备注', long: true }
  ],
  defaults: { level: 2, status: 0 },
  actions: [
    {
      label: '解约',
      type: 'danger',
      perm: 'gd:agent:quit',
      show: r => r.status !== 2,
      click: r => { qt.row = r; qt.mode = r.level === 2 ? 'parent' : 'platform'; qt.reason = ''; qt.visible = true }
    }
  ]
}
</script>
