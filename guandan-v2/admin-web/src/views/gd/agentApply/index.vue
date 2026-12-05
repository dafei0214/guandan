<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { post } from '@/api/request'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const L1_ST = { 0: '待审/无需', 1: '已同意', 2: '已拒绝' }

const config = {
  title: '代理申请',
  api: '/admin/gd/agentApply',
  perm: 'gd:agentApply',
  nameField: 'realName',
  noAdd: true,
  noEdit: true,
  noDelete: true,
  help: '审核会员提交的一级城市代理 / 二级区县推广员入驻申请。审核一级代理时自动校验城市独家冲突；审核通过后自动创建或激活代理档案。',
  search: [
    { prop: 'applyLevel', label: '申请层级', type: 'dict', dict: 'gd_agent_level' },
    { prop: 'city', label: '申请城市' },
    { prop: 'auditStatus', label: '平台审核', type: 'dict', dict: 'gd_audit_status' },
    { prop: 'realName', label: '联系人' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 },
    { prop: 'realName', label: '联系人', link: true, minWidth: 92 },
    { prop: 'memberName', label: '会员昵称', sortable: false, minWidth: 100 },
    { prop: 'phone', label: '联系电话', minWidth: 118 },
    { prop: 'applyLevel', label: '申请层级', dict: 'gd_agent_level', minWidth: 120 },
    { prop: 'city', label: '申请城市', minWidth: 88 },
    { prop: 'district', label: '区县', minWidth: 82 },
    { prop: 'parentName', label: '挂靠一级', sortable: false, minWidth: 118 },
    { prop: 'l1Status', label: '一级初审', minWidth: 88, formatter: r => (r.applyLevel === 1 || !r.parentAgentId) ? '无需' : (L1_ST[r.l1Status] || '-') },
    { prop: 'auditStatus', label: '平台审核', dict: 'gd_audit_status', minWidth: 88 },
    { prop: 'createTime', label: '提交时间', minWidth: 150 }
  ],
  detail: [
    { prop: 'id', label: 'ID' }, { prop: 'memberName', label: '申请会员' }, { prop: 'realName', label: '联系人' },
    { prop: 'phone', label: '联系电话' }, { prop: 'applyLevel', label: '申请层级', dict: 'gd_agent_level' },
    { prop: 'province', label: '省份' }, { prop: 'city', label: '城市' }, { prop: 'district', label: '区县' },
    { prop: 'parentName', label: '挂靠一级代理' }, { prop: 'auditStatus', label: '平台审核', dict: 'gd_audit_status' },
    { prop: 'auditBy', label: '审核人' }, { prop: 'auditTime', label: '审核时间' },
    { prop: 'intro', label: '资源与推广意向', long: true }, { prop: 'auditRemark', label: '审核意见', long: true }
  ],
  actions: [
    {
      label: '通过',
      type: 'success',
      perm: 'gd:agentApply:audit',
      show: r => r.auditStatus === 0,
      click: async (r, ctx) => {
        const { value } = await ElMessageBox.prompt(`确认通过【${r.realName}】的${r.applyLevel === 1 ? '一级城市代理' : '二级代理'}（${r.city}）申请？`, '通过审核', {
          inputPlaceholder: '审核备注（选填）', closeOnClickModal: false
        })
        const res = await post(`/admin/gd/agentApply/${r.id}/audit`, { approve: true, remark: value || '审核通过' })
        ElMessage.success(res.msg); ctx.load()
      }
    },
    {
      label: '驳回',
      type: 'danger',
      perm: 'gd:agentApply:audit',
      show: r => r.auditStatus === 0,
      click: async (r, ctx) => {
        const { value } = await ElMessageBox.prompt(`请填写驳回【${r.realName}】的原因`, '驳回申请', { closeOnClickModal: false })
        const res = await post(`/admin/gd/agentApply/${r.id}/audit`, { approve: false, remark: value || '暂不符合条件' })
        ElMessage.success(res.msg); ctx.load()
      }
    }
  ]
}
</script>
