<template>
  <CrudPage ref="crud" :config="config">
    <template #form-confirmPaid="{ form }">
      <el-switch v-model="form.confirmPaid" :disabled="!canConfirm" active-text="已线下收款，立即发卡" inactive-text="仅生成待支付订单" style="--el-switch-on-color:#34c759" />
    </template>
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { hasPerm } from '@/utils/perm'

const canConfirm = hasPerm('gd:cardOrder:confirm')

const crud = ref()

const config = {
  title: '开卡订单', api: '/admin/gd/cardOrder', perm: 'gd:cardOrder', addText: '代客下单', noEdit: true, nameField: 'orderNo',
  help: '用户在H5“会员中心”选择卡类型与基地下单。线下收款后可“确认收款”自动发卡。当前支付为模拟通道，接入微信支付后自动回调。',
  search: [
    { prop: 'orderNo', label: '订单号' }, { prop: 'memberId', label: '会员', type: 'member' }, { prop: 'payStatus', label: '支付状态', type: 'dict', dict: 'gd_pay_status' },
    { prop: 'baseId', label: '适用基地', type: 'base' }, { prop: 'cardName', label: '卡名称' }, { prop: 'payChannel', label: '支付渠道', type: 'dict', dict: 'gd_pay_channel' },
    { prop: 'createTime', label: '下单时间', type: 'daterange' }
  ],
  columns: [
    { prop: 'orderNo', label: '订单号', link: true, minWidth: 190 }, { prop: 'memberName', label: '会员', sortable: false }, { prop: 'cardName', label: '卡名称' },
    { prop: 'baseName', label: '适用基地', sortable: false, minWidth: 150 }, { prop: 'amount', label: '金额', type: 'money', minWidth: 90 },
    { prop: 'payStatus', label: '支付状态', dict: 'gd_pay_status', minWidth: 90 }, { prop: 'payChannel', label: '支付渠道', dict: 'gd_pay_channel', minWidth: 90 },
    { prop: 'payTime', label: '支付时间', minWidth: 160 }, { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'memberId', label: '会员', type: 'member', required: true, span: 24 }, { prop: 'cardTypeId', label: '卡类型', type: 'cardType', required: true },
    { prop: 'baseId', label: '适用基地', type: 'base', required: true },
    { prop: 'confirmPaid', label: '确认收款', type: 'custom', addOnly: true, span: 24, help: '开启后订单直接标记为“线下收款”并自动发卡，需具备“确认收款”权限' }
  ],
  detail: [
    { prop: 'orderNo', label: '订单号' }, { prop: 'memberName', label: '会员' }, { prop: 'cardName', label: '卡名称' }, { prop: 'baseName', label: '适用基地' },
    { prop: 'amount', label: '金额', type: 'money' }, { prop: 'payStatus', label: '支付状态', dict: 'gd_pay_status' }, { prop: 'payChannel', label: '支付渠道', dict: 'gd_pay_channel' },
    { prop: 'payTime', label: '支付时间' }, { prop: 'transactionNo', label: '支付流水号' }, { prop: 'createTime', label: '下单时间' }, { prop: 'remark', label: '备注', long: true }
  ],
  actions: [
    { label: '确认收款', perm: 'gd:cardOrder:confirm', show: r => r.payStatus === 0, click: async (r, c) => {
      await ElMessageBox.confirm(`确认已线下收取 ¥${r.amount} 并为会员开卡？`, '确认收款', { type: 'warning', closeOnClickModal: false })
      const res = await c.put('/admin/gd/cardOrder/confirm/' + r.orderNo); ElMessage.success(res.msg); c.load() } },
    { label: '取消订单', perm: 'gd:cardOrder:edit', type: 'danger', show: r => r.payStatus === 0, click: async (r, c) => {
      await ElMessageBox.confirm('确定取消该订单？', '提示', { type: 'warning', closeOnClickModal: false })
      await c.put('/admin/gd/cardOrder/cancel/' + r.id); ElMessage.success('已取消'); c.load() } }
  ]
}
</script>
