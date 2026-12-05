<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
async function verify(c) {
  const { value } = await ElMessageBox.prompt('输入会员出示的 8 位核销码', '核销商品订单', { inputPattern: /^\d{8}$/, inputErrorMessage: '核销码为 8 位数字', closeOnClickModal: false })
  const res = await c.put('/admin/gd/goodsOrder/verify', { code: value }); ElMessage.success(res.msg); c.load()
}
const config = {
  title: '商品订单', api: '/admin/gd/goodsOrder', perm: 'gd:goodsOrder', noAdd: true, noEdit: true, noDelete: true, nameField: 'orderNo',
  help: '会员在“周边商家”购买的商品订单，支持余额或模拟微信支付。支付后生成 8 位核销码，由商家在 H5 工作台核销（平台也可代为核销）。核销时按商家抽成比例计算平台服务费，月度结算时汇总。\n未核销的订单可退款：余额支付退回余额，其他渠道原路退回。超过 30 分钟未支付自动关闭。',
  toolbar: [{ label: '核销', icon: 'Check', type: 'primary', plain: false, perm: 'gd:goodsOrder:verify', click: (c) => verify(c) }],
  search: [{ prop: 'orderNo', label: '订单号' }, { prop: 'verifyCode', label: '核销码' }, { prop: 'merchantId', label: '商家', type: 'merchant' }, { prop: 'memberId', label: '会员', type: 'member' },
    { prop: 'payStatus', label: '支付状态', type: 'dict', dict: 'gd_pay_status' }, { prop: 'verifyStatus', label: '核销状态', type: 'dict', dict: 'gd_goods_verify_status' }, { prop: 'createTime', label: '下单时间', type: 'daterange' }],
  columns: [
    { prop: 'orderNo', label: '订单号', link: true, minWidth: 180 }, { prop: 'goodsName', label: '商品', minWidth: 160 }, { prop: 'merchantName', label: '商家', sortable: false, minWidth: 140 }, { prop: 'baseName', label: '基地', sortable: false, minWidth: 140 },
    { prop: 'memberName', label: '会员', sortable: false }, { prop: 'amount', label: '金额', minWidth: 80, formatter: r => '¥' + r.amount }, { prop: 'payAmount', label: '实付', minWidth: 80, formatter: r => '¥' + (r.payAmount ?? r.amount) },
    { prop: 'payStatus', label: '支付', dict: 'gd_pay_status', minWidth: 80 }, { prop: 'payChannel', label: '渠道', dict: 'gd_pay_channel', minWidth: 90 },
    { prop: 'verifyStatus', label: '核销', dict: 'gd_goods_verify_status', minWidth: 80 }, { prop: 'commissionAmount', label: '服务费', minWidth: 80 }, { prop: 'createTime', label: '下单时间', minWidth: 160 }
  ],
  detail: [
    { prop: 'orderNo', label: '订单号' }, { prop: 'goodsName', label: '商品' }, { prop: 'quantity', label: '数量' }, { prop: 'amount', label: '金额' }, { prop: 'discountAmount', label: '券抵扣' }, { prop: 'payAmount', label: '实付' }, { prop: 'baseName', label: '基地' }, { prop: 'remark', label: '备注' },
    { prop: 'merchantName', label: '商家' }, { prop: 'memberName', label: '会员' }, { prop: 'payStatus', label: '支付状态', dict: 'gd_pay_status' }, { prop: 'payChannel', label: '支付渠道', dict: 'gd_pay_channel' },
    { prop: 'payTime', label: '支付时间' }, { prop: 'verifyCode', label: '核销码' }, { prop: 'verifyStatus', label: '核销状态', dict: 'gd_goods_verify_status' }, { prop: 'verifyTime', label: '核销时间' },
    { prop: 'verifyBy', label: '核销人' }, { prop: 'expireTime', label: '有效期至' }, { prop: 'commissionAmount', label: '平台服务费' }, { prop: 'settleId', label: '结算单ID' }, { prop: 'refundReason', label: '退款原因', long: true }
  ],
  actions: [
    { label: '退款', perm: 'gd:goodsOrder:refund', type: 'danger', show: r => r.payStatus === 1 && r.verifyStatus === 0, click: async (r, c) => {
      const { value } = await ElMessageBox.prompt(`退款 ¥${r.amount}（余额支付退回余额）。请填写原因：`, '订单退款', { inputPattern: /\S+/, inputErrorMessage: '请填写原因', closeOnClickModal: false })
      const res = await c.put('/admin/gd/goodsOrder/refund/' + r.id, { reason: value }); ElMessage.success(res.msg); c.load() } }
  ]
}
</script>
