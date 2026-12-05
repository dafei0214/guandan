<template>
  <CrudPage :config="config">
    <template #detail="{ row }">
      <template v-if="row && row.items">
        <div class="sec">商品明细</div>
        <el-table :data="row.items" size="small" border>
          <el-table-column label="商品" min-width="200"><template #default="{ row: it }"><div class="gi"><img :src="it.cover" />{{ it.goodsName }}</div></template></el-table-column>
          <el-table-column label="规格" prop="specName" min-width="120" />
          <el-table-column label="单价" width="90"><template #default="{ row: it }">¥{{ it.price }}</template></el-table-column>
          <el-table-column label="数量" prop="quantity" width="70" />
          <el-table-column label="小计" width="100"><template #default="{ row: it }">¥{{ it.amount }}</template></el-table-column>
        </el-table>
        <div class="sec">物流轨迹</div>
        <el-timeline v-if="row.logistics?.length" style="padding-left:4px">
          <el-timeline-item v-for="t in row.logistics" :key="t.id" :timestamp="t.traceTime + (t.location ? ' · ' + t.location : '')">{{ t.content }}</el-timeline-item>
        </el-timeline>
        <div v-else class="tip">暂无物流信息</div>
      </template>
    </template>
  </CrudPage>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const COMPANIES = '顺丰速运、中通快递、圆通速递、韵达快递、申通快递、京东物流、EMS'
async function ship(r, c) {
  const { value: company } = await ElMessageBox.prompt(`快递公司（如 ${COMPANIES}）`, `发货：${r.orderNo}`, { inputValue: '顺丰速运', inputPattern: /\S+/, inputErrorMessage: '请填写快递公司', closeOnClickModal: false })
  const { value: no } = await ElMessageBox.prompt(`收货人：${r.receiver} ${r.receiverPhone}\n${r.receiverAddress}\n\n请输入快递单号`, '快递单号', { inputPattern: /^[A-Za-z0-9]{6,30}$/, inputErrorMessage: '单号为 6-30 位字母数字', closeOnClickModal: false })
  const res = await c.put('/admin/gd/shopOrder/ship/' + r.id, { expressCompany: company, expressNo: no }); ElMessage.success(res.msg); c.load()
}
async function trace(r, c) {
  const { value } = await ElMessageBox.prompt('物流动态（如：快件已到达【南京转运中心】）', '添加物流轨迹', { inputPattern: /\S+/, inputErrorMessage: '请填写', closeOnClickModal: false })
  const res = await c.post('/admin/gd/shopOrder/trace/' + r.id, { content: value }); ElMessage.success(res.msg)
}
async function receive(r, c) {
  await ElMessageBox.confirm('确认买家已签收？将把订单置为已完成。', '代确认收货', { type: 'warning' })
  const res = await c.put('/admin/gd/shopOrder/receive/' + r.id); ElMessage.success(res.msg); c.load()
}
async function refund(r, c) {
  const { value } = await ElMessageBox.prompt(`退款 ¥${r.payAmount} 给 ${r.memberName}（余额支付退回余额，其余原路退回），库存同步恢复。请填写原因：`, '订单退款', { inputPattern: /\S+/, inputErrorMessage: '请填写原因', closeOnClickModal: false })
  const res = await c.put('/admin/gd/shopOrder/refund/' + r.id, { reason: value }); ElMessage.success(res.msg); c.load()
}
const config = {
  title: '商城订单', api: '/admin/gd/shopOrder', perm: 'gd:shopOrder', noAdd: true, noEdit: true, noDelete: true, nameField: 'orderNo', detailWidth: '860px',
  help: '会员在 H5 供应商城下单并支付后为“待发货”，在这里填写快递公司与单号发货，可继续添加物流轨迹，会员在“我的商城订单”查看。\n未发货的订单会员可自行取消并全额退款；已发货/已完成的售后退款由平台处理。发货后超过“参数配置 → 商城自动收货天数”自动确认收货。',
  search: [{ prop: 'orderNo', label: '订单号' }, { prop: 'memberId', label: '会员', type: 'member' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_shop_order_status' },
    { prop: 'expressNo', label: '快递单号' }, { prop: 'createTime', label: '下单时间', type: 'daterange' }],
  columns: [
    { prop: 'orderNo', label: '订单号', link: true, minWidth: 180 }, { prop: 'memberName', label: '会员', sortable: false, minWidth: 100 }, { prop: 'goodsSummary', label: '商品', minWidth: 200 },
    { prop: 'itemCount', label: '件数', minWidth: 60 }, { prop: 'payAmount', label: '实付', minWidth: 90, formatter: r => '¥' + r.payAmount }, { prop: 'freight', label: '运费', minWidth: 70 },
    { prop: 'receiver', label: '收货人', minWidth: 90 }, { prop: 'status', label: '状态', dict: 'gd_shop_order_status', minWidth: 90 },
    { prop: 'expressNo', label: '物流', minWidth: 160, formatter: r => r.expressNo ? `${r.expressCompany} ${r.expressNo}` : '-' }, { prop: 'createTime', label: '下单时间', minWidth: 160 }
  ],
  detail: [
    { prop: 'orderNo', label: '订单号' }, { prop: 'status', label: '状态', dict: 'gd_shop_order_status' }, { prop: 'memberName', label: '会员' }, { prop: 'payChannel', label: '支付方式', dict: 'gd_pay_channel' },
    { prop: 'goodsAmount', label: '商品金额' }, { prop: 'freight', label: '运费' }, { prop: 'payAmount', label: '实付金额' }, { prop: 'payTime', label: '支付时间' },
    { prop: 'receiver', label: '收货人', formatter: r => `${r.receiver} ${r.receiverPhone}` }, { prop: 'receiverAddress', label: '收货地址', long: true }, { prop: 'remark', label: '买家留言', long: true },
    { prop: 'expressCompany', label: '快递公司' }, { prop: 'expressNo', label: '快递单号' }, { prop: 'shipTime', label: '发货时间' }, { prop: 'receiveTime', label: '收货时间' },
    { prop: 'transactionNo', label: '交易流水' }, { prop: 'cancelReason', label: '取消/退款原因', long: true }
  ],
  actions: [
    { label: '发货', perm: 'gd:shopOrder:ship', type: 'primary', show: r => r.status === 1, click: ship },
    { label: '物流动态', perm: 'gd:shopOrder:ship', show: r => r.status === 2, click: trace },
    { label: '确认收货', perm: 'gd:shopOrder:ship', show: r => r.status === 2, click: receive },
    { label: '退款', perm: 'gd:shopOrder:refund', type: 'danger', show: r => [1, 2, 3].includes(r.status), click: refund }
  ]
}
</script>
<style scoped>
.sec { font-weight: 600; margin: 16px 0 8px; }
.gi { display: flex; align-items: center; gap: 8px; } .gi img { width: 36px; height: 36px; border-radius: 6px; object-fit: cover; }
.tip { font-size: 13px; color: var(--el-text-color-secondary); }
</style>
