<template>
  <CrudPage ref="crud" :config="config" />
</template>
<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { post } from '@/api/request'

const crud = ref()
const TYPES = { 1: '赛场争议', 2: '约局爽约', 3: '门店服务', 4: '封号申诉(7日)' }
const ACTIONS = { WARN: '口头警告', REFUND: '原路退款', UNBAN: '解除封禁', DEDUCT_CREDIT: '扣除信用分', BAN: '封禁账号', REJECT: '驳回维持原判' }

async function reply(r) {
  try {
    const { value } = await ElMessageBox.prompt('请输入 24 小时首次响应说明', '受理响应')
    const res = await post(`/admin/gd/complaint/${r.id}/reply`, { note: value })
    ElMessage.success(res.msg); crud.value?.load?.()
  } catch {}
}
async function rule(r) {
  try {
    const { value } = await ElMessageBox.prompt('输入格式：动作|说明（WARN/REFUND/UNBAN/DEDUCT_CREDIT/BAN/REJECT）', '最终裁定（审裁分离）', {
      inputValue: r.ticketType === 4 ? 'UNBAN|核实无误予以解封' : 'WARN|已提醒相关方规范赛纪'
    })
    const [action, ...rest] = String(value || 'WARN|已处理').split('|')
    const res = await post(`/admin/gd/complaint/${r.id}/rule`, { action: action.trim(), note: rest.join('|') || '已裁定' })
    ElMessage.success(res.msg); crud.value?.load?.()
  } catch {}
}

const config = {
  title: '投诉与封号申诉', api: '/admin/gd/complaint', perm: 'gd:complaint', noAdd: true, noEdit: true, noDelete: true,
  help: 'BP §15.4 闭环流程：投诉承诺 24 小时内首次响应，封号申诉开放 7 日；非超管账号强制执行「首次受理人与最终裁定人分离」。',
  search: [
    { prop: 'ticketNo', label: '工单号' },
    { prop: 'ticketType', label: '类型', type: 'select', options: Object.entries(TYPES).map(([value, label]) => ({ label, value: Number(value) })) },
    { prop: 'status', label: '状态', type: 'dict', dict: 'gd_complaint_status' }
  ],
  columns: [
    { prop: 'ticketNo', label: '工单号', minWidth: 146 },
    { prop: 'ticketType', label: '类型', minWidth: 108, formatter: r => TYPES[r.ticketType] || '其他' },
    { prop: 'memberName', label: '提交会员', sortable: false, minWidth: 88 },
    { prop: 'title', label: '标题', link: true, minWidth: 180, showOverflowTooltip: true },
    { prop: 'slaDeadline', label: '24h响应截止', minWidth: 148, formatter: r => (r.slaOverdue ? '⚠️超时 ' : '') + (r.slaDeadline || '').replace('T', ' ').slice(0, 16) },
    { prop: 'firstReplyBy', label: '受理人', minWidth: 78 },
    { prop: 'rulingAction', label: '裁定', minWidth: 96, formatter: r => ACTIONS[r.rulingAction] || r.rulingAction || '-' },
    { prop: 'rulingBy', label: '裁定人', minWidth: 78 },
    { prop: 'status', label: '状态', dict: 'gd_complaint_status', minWidth: 78 },
    { prop: 'createTime', label: '提交时间', minWidth: 148 }
  ],
  actions: [
    { label: '24h响应', type: 'warning', perm: 'gd:complaint:reply', show: r => r.status === 0, click: reply },
    { label: '裁定', type: 'primary', perm: 'gd:complaint:rule', show: r => r.status === 0 || r.status === 1, click: rule }
  ]
}
</script>
