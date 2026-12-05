<template>
  <CrudPage ref="crud" :config="config" />
</template>
<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { post } from '@/api/request'

const crud = ref()
async function issue(r) {
  try {
    const { value } = await ElMessageBox.prompt(`为【${r.invoiceTitle}】¥${r.amount} 开具电子发票，请输入发票号码`, '确认开票', {
      inputValue: 'DZ' + Date.now()
    })
    const res = await post(`/admin/gd/invoiceApply/${r.id}/audit`, { approve: true, invoiceNo: value, remark: '已发送至用户邮箱' })
    ElMessage.success(res.msg || '已开票'); crud.value?.load?.()
  } catch {}
}
async function reject(r) {
  try {
    const { value } = await ElMessageBox.prompt('请输入驳回原因', '驳回开票申请')
    const res = await post(`/admin/gd/invoiceApply/${r.id}/audit`, { approve: false, remark: value })
    ElMessage.success(res.msg || '已驳回'); crud.value?.load?.()
  } catch {}
}

const config = {
  title: '电子发票台账', api: '/admin/gd/invoiceApply', perm: 'gd:invoiceApply', noAdd: true, noEdit: true, noDelete: true,
  help: '只读防篡改台账：由财务专员统一审核开具电子发票并站内信通知会员。',
  search: [{ prop: 'applyNo', label: '申请单号' }, { prop: 'invoiceTitle', label: '发票抬头' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_invoice_status' }],
  columns: [
    { prop: 'applyNo', label: '申请单号', minWidth: 146 },
    { prop: 'memberName', label: '会员', sortable: false, minWidth: 86 },
    { prop: 'titleType', label: '类型', minWidth: 66, formatter: r => r.titleType === 2 ? '企业' : '个人' },
    { prop: 'invoiceTitle', label: '发票抬头', minWidth: 180, showOverflowTooltip: true },
    { prop: 'taxNo', label: '税号', minWidth: 165 },
    { prop: 'amount', label: '金额', type: 'money', minWidth: 86 },
    { prop: 'email', label: '接收邮箱', minWidth: 165 },
    { prop: 'invoiceNo', label: '发票号', minWidth: 136 },
    { prop: 'status', label: '状态', dict: 'gd_invoice_status', minWidth: 80 },
    { prop: 'createTime', label: '申请时间', minWidth: 148 }
  ],
  actions: [
    { label: '开票', type: 'success', perm: 'gd:invoiceApply:audit', show: r => r.status === 0, click: issue },
    { label: '驳回', type: 'danger', perm: 'gd:invoiceApply:audit', show: r => r.status === 0, click: reject }
  ]
}
</script>
