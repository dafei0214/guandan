<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const config = {
  title: '充值订单', api: '/admin/gd/rechargeOrder', perm: 'gd:rechargeOrder', noAdd: true, noEdit: true, noDelete: true, nameField: 'orderNo',
  help: '会员在 H5“我的钱包”发起的充值。超过 30 分钟未支付由“卡券过期处理”任务自动关闭。\n退款：退回充值本金并扣回赠送金额，要求会员当前余额不少于“充值 + 赠送”，否则需先线下协商。',
  search: [{ prop: 'orderNo', label: '订单号' }, { prop: 'memberId', label: '会员', type: 'member' }, { prop: 'payStatus', label: '支付状态', type: 'dict', dict: 'gd_pay_status' }, { prop: 'createTime', label: '下单时间', type: 'daterange' }],
  columns: [
    { prop: 'orderNo', label: '订单号', link: true, minWidth: 180 }, { prop: 'memberName', label: '会员', sortable: false },
    { prop: 'planName', label: '套餐', minWidth: 120 }, { prop: 'payAmount', label: '充值', minWidth: 90, formatter: r => '¥' + r.payAmount },
    { prop: 'giftAmount', label: '赠送', minWidth: 80, formatter: r => '¥' + (r.giftAmount ?? 0) },
    { prop: 'payStatus', label: '支付状态', dict: 'gd_pay_status', minWidth: 90 }, { prop: 'payChannel', label: '渠道', dict: 'gd_pay_channel', minWidth: 90 },
    { prop: 'payTime', label: '支付时间', minWidth: 160 }, { prop: 'createTime', label: '下单时间', minWidth: 160 }
  ],
  detail: [
    { prop: 'orderNo', label: '订单号' }, { prop: 'memberName', label: '会员' }, { prop: 'planName', label: '套餐' }, { prop: 'payAmount', label: '充值金额' },
    { prop: 'giftAmount', label: '赠送金额' }, { prop: 'payStatus', label: '支付状态', dict: 'gd_pay_status' }, { prop: 'payChannel', label: '支付渠道', dict: 'gd_pay_channel' },
    { prop: 'payTime', label: '支付时间' }, { prop: 'transactionNo', label: '支付流水号' }, { prop: 'refundAmount', label: '退款金额' }, { prop: 'refundTime', label: '退款时间' },
    { prop: 'refundReason', label: '退款原因', long: true }, { prop: 'createTime', label: '下单时间' }
  ],
  actions: [
    { label: '退款', perm: 'gd:rechargeOrder:refund', type: 'danger', show: r => r.payStatus === 1, click: async (r, c) => {
      const { value } = await ElMessageBox.prompt(`退回充值 ¥${r.payAmount}，并扣回赠送 ¥${r.giftAmount ?? 0}。请填写退款原因：`, '充值退款', { inputPattern: /\S+/, inputErrorMessage: '请填写原因', closeOnClickModal: false })
      const res = await c.put('/admin/gd/rechargeOrder/refund/' + r.id, { reason: value }); ElMessage.success(res.msg); c.load() } }
  ]
}
</script>
