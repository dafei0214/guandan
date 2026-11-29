<template>
  <CrudPage ref="crud" :config="config">
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()

const config = {
  title: '入驻申请', api: '/admin/gd/baseApply', perm: 'gd:baseApply', noAdd: true, noEdit: true, nameField: 'baseName',
  help: '用户在H5“我的-基地入驻”提交资料。审核通过后自动创建基地并将申请人设为基地负责人，结果通过订阅消息通知申请人。',
  defaultQuery: {},
  search: [
    { prop: 'baseName', label: '基地名称' }, { prop: 'status', label: '审核状态', type: 'dict', dict: 'gd_audit_status' },
    { prop: 'contact', label: '联系人' }, { prop: 'phone', label: '电话' }, { prop: 'city', label: '城市' }, { prop: 'createTime', label: '申请时间', type: 'daterange' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'baseName', label: '基地名称', link: true, minWidth: 160 }, { prop: 'memberName', label: '申请人', sortable: false },
    { prop: 'contact', label: '联系人' }, { prop: 'phone', label: '电话', minWidth: 120 }, { prop: 'city', label: '城市', minWidth: 80 }, { prop: 'address', label: '地址', minWidth: 200 },
    { prop: 'status', label: '审核状态', dict: 'gd_audit_status', minWidth: 90 }, { prop: 'auditBy', label: '审核人' }, { prop: 'createTime', label: '申请时间', minWidth: 160 }
  ],
  detail: [
    { prop: 'baseName', label: '基地名称' }, { prop: 'memberName', label: '申请人' }, { prop: 'contact', label: '联系人' }, { prop: 'phone', label: '电话' },
    { prop: 'city', label: '城市' }, { prop: 'address', label: '地址' }, { prop: 'longitude', label: '经度' }, { prop: 'latitude', label: '纬度' },
    { prop: 'tableCount', label: '牌桌数' }, { prop: 'businessHours', label: '营业时间' }, { prop: 'status', label: '审核状态', dict: 'gd_audit_status' },
    { prop: 'createTime', label: '申请时间' }, { prop: 'auditBy', label: '审核人' }, { prop: 'auditTime', label: '审核时间' }, { prop: 'auditRemark', label: '审核意见', long: true },
    { prop: 'licenseImg', label: '营业执照', type: 'image' }, { prop: 'photos', label: '场地照片', type: 'images' }, { prop: 'intro', label: '介绍', long: true }
  ],
  actions: [
    { label: '通过', perm: 'gd:baseApply:audit', type: 'success', show: r => r.status === 0, click: async (r, c) => {
      await ElMessageBox.confirm(`确认通过【${r.baseName}】的入驻申请？将自动创建基地。`, '审核通过', { type: 'success', closeOnClickModal: false })
      const res = await c.put('/admin/gd/baseApply/audit', { id: r.id, status: 1, auditRemark: '资料齐全，审核通过' }); ElMessage.success(res.msg); c.load() } },
    { label: '驳回', perm: 'gd:baseApply:audit', type: 'danger', show: r => r.status === 0, click: async (r, c) => {
      const { value } = await ElMessageBox.prompt('请填写驳回原因（将通知申请人）', '驳回申请', { inputPattern: /\S+/, inputErrorMessage: '请填写原因', closeOnClickModal: false })
      const res = await c.put('/admin/gd/baseApply/audit', { id: r.id, status: 2, auditRemark: value }); ElMessage.success(res.msg); c.load() } }
  ]
}
</script>
