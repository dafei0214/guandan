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
  title: '支付与退款流水',
  api: '/admin/gd/paymentOrder',
  perm: 'gd:paymentOrder',
  nameField: 'orderNo',
  noAdd: true,
  noEdit: true,
  help: '统一管理赛事报名服务费与商家引流套餐的合规模拟支付流水。支持幂等交易号追溯、超时自动关单（默认15分钟）、后台确认收款及赛前退款审核（审核通过后自动释放名额并退回优惠券）。',
  search: [
    { prop: 'orderNo', label: '订单号' },
    { prop: 'bizType', label: '业务类型', type: 'dict', dict: 'gd_pay_biz_type' },
    { prop: 'payStatus', label: '支付状态', type: 'dict', dict: 'gd_order_pay_status' },
    { prop: 'memberId', label: '会员', type: 'member' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 },
    { prop: 'orderNo', label: '订单号', link: true, minWidth: 165 },
    { prop: 'bizType', label: '业务类型', dict: 'gd_pay_biz_type', minWidth: 92 },
    { prop: 'bizTitle', label: '业务名称', minWidth: 180 },
    { prop: 'memberName', label: '会员昵称', sortable: false, minWidth: 105 },
    { prop: 'feeAmount', label: '应付', type: 'money', minWidth: 80 },
    { prop: 'discountAmount', label: '券抵扣', type: 'money', minWidth: 80 },
    { prop: 'payAmount', label: '实付', type: 'money', minWidth: 84 },
    { prop: 'payStatus', label: '状态', dict: 'gd_order_pay_status', minWidth: 96 },
    { prop: 'payTime', label: '支付时间', minWidth: 155 },
    { prop: 'createTime', label: '创建时间', minWidth: 155 }
  ],
  actions: [
    {
      label: '确认收款',
      type: 'success',
      perm: 'gd:paymentOrder:edit',
      show: r => r.payStatus === 0,
      click: async (r, ctx) => {
        await ElMessageBox.confirm(`确认将订单【${r.orderNo}】标记为已收款并生效吗？`, '确认收款', { closeOnClickModal: false })
        const res = await post(`/admin/gd/paymentOrder/${r.orderNo}/confirm`)
        ElMessage.success(res.msg || '操作成功')
        ctx.load()
      }
    },
    {
      label: '同意退款',
      type: 'warning',
      perm: 'gd:paymentOrder:refund',
      show: r => r.payStatus === 2 || r.payStatus === 1,
      click: async (r, ctx) => {
        const { value } = await ElMessageBox.prompt(`同意退款 ¥${r.payAmount} 并原路模拟退回（自动退回优惠券与释放名额）？`, '退款审核', {
          inputPlaceholder: '审核备注（选填）',
          closeOnClickModal: false
        })
        const res = await post(`/admin/gd/paymentOrder/${r.id}/refund`, { approve: true, remark: value || '审核通过' })
        ElMessage.success(res.msg || '已退款')
        ctx.load()
      }
    },
    {
      label: '驳回退款',
      type: 'danger',
      perm: 'gd:paymentOrder:refund',
      show: r => r.payStatus === 2,
      click: async (r, ctx) => {
        const { value } = await ElMessageBox.prompt('请输入驳回退款的原因', '驳回退款', { closeOnClickModal: false })
        const res = await post(`/admin/gd/paymentOrder/${r.id}/refund`, { approve: false, remark: value || '不符合退费条件' })
        ElMessage.success(res.msg || '已驳回')
        ctx.load()
      }
    }
  ]
}
</script>
