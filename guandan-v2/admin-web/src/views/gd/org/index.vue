<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { post } from '@/api/request'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const config = {
  title: '俱乐部与门店',
  api: '/admin/gd/org',
  perm: 'gd:org',
  nameField: 'name',
  help: '俱乐部/连锁门店组织管理。一个组织可挂载多个合作基地（在“基地信息”中绑定所属组织ID），审核通过后负责人会员自动加入组织并获得负责人身份。',
  search: [
    { prop: 'name', label: '组织名称' },
    { prop: 'orgType', label: '类型', type: 'dict', dict: 'gd_org_type' },
    { prop: 'city', label: '城市' },
    { prop: 'auditStatus', label: '审核状态', type: 'dict', dict: 'gd_audit_status' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 },
    { prop: 'cover', label: '封面', type: 'image', minWidth: 70 },
    { prop: 'name', label: '组织名称', link: true, minWidth: 180 },
    { prop: 'orgType', label: '类型', dict: 'gd_org_type', minWidth: 100 },
    { prop: 'city', label: '城市', minWidth: 80 },
    { prop: 'contact', label: '负责人', minWidth: 90 },
    { prop: 'phone', label: '联系电话', minWidth: 120 },
    { prop: 'baseCount', label: '下辖基地', sortable: false, minWidth: 84, align: 'center' },
    { prop: 'memberCount', label: '成员数', minWidth: 78, align: 'center' },
    { prop: 'auditStatus', label: '审核', dict: 'gd_audit_status', minWidth: 86 },
    { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 76 },
    { prop: 'createTime', label: '创建时间', minWidth: 155 }
  ],
  form: [
    { prop: 'name', label: '组织名称', required: true },
    { prop: 'orgType', label: '组织类型', type: 'radio', dict: 'gd_org_type', required: true },
    { prop: 'city', label: '所在城市', required: true },
    { prop: 'address', label: '总部地址' },
    { prop: 'contact', label: '负责人姓名', required: true },
    { prop: 'phone', label: '联系电话', required: true },
    { prop: 'ownerMemberId', label: '负责人会员', type: 'member' },
    { prop: 'status', label: '启用状态', type: 'radio', dict: 'sys_normal_disable' },
    { prop: 'cover', label: '组织封面', type: 'image' },
    { prop: 'intro', label: '组织简介', type: 'textarea' }
  ],
  defaults: { orgType: 1, status: 0, auditStatus: 1 },
  actions: [
    {
      label: '通过',
      type: 'success',
      perm: 'gd:org:audit',
      show: r => r.auditStatus === 0,
      click: async (r, ctx) => {
        const { value } = await ElMessageBox.prompt(`确认审核通过【${r.name}】的入驻申请？`, '入驻审核', {
          inputValue: '资质齐全，审核通过',
          closeOnClickModal: false
        })
        await post(`/admin/gd/org/${r.id}/audit`, { auditStatus: 1, auditRemark: value })
        ElMessage.success('已审核通过')
        ctx.load()
      }
    },
    {
      label: '驳回',
      type: 'danger',
      perm: 'gd:org:audit',
      show: r => r.auditStatus === 0,
      click: async (r, ctx) => {
        const { value } = await ElMessageBox.prompt('请输入驳回理由', '驳回入驻', { closeOnClickModal: false })
        await post(`/admin/gd/org/${r.id}/audit`, { auditStatus: 2, auditRemark: value || '资料待完善' })
        ElMessage.success('已驳回')
        ctx.load()
      }
    }
  ]
}
</script>
