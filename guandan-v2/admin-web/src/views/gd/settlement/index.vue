<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
async function gen(c) {
  const { value } = await ElMessageBox.prompt('结算月份（YYYY-MM），将汇总该月已核销且未结算的商品订单', '生成结算单', { inputValue: dayjs().subtract(1, 'month').format('YYYY-MM'), inputPattern: /^\d{4}-\d{2}$/, inputErrorMessage: '格式如 2026-11', closeOnClickModal: false })
  const res = await c.post('/admin/gd/settlement', { period: value }); ElMessage.success(res.msg); c.load()
}
const config = {
  title: '结算单', api: '/admin/gd/settlement', perm: 'gd:settlement', noAdd: true, noEdit: true, noDelete: true, nameField: 'settleNo',
  help: '“商家月度结算”定时任务每月 1 日凌晨 2 点按上月已核销订单为每个商家生成结算单：应结金额 = 核销总额 − 平台服务费。也可手动“生成结算单”补跑，同一商家同一月份只会生成一次。\n线下打款后点“确认打款”，商家会收到通知。',
  toolbar: [{ label: '生成结算单', icon: 'Plus', type: 'primary', plain: false, perm: 'gd:settlement:add', click: (c) => gen(c) }],
  search: [{ prop: 'settleNo', label: '结算单号' }, { prop: 'merchantId', label: '商家', type: 'merchant' }, { prop: 'period', label: '月份' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_settle_status' }],
  columns: [
    { prop: 'settleNo', label: '结算单号', link: true, minWidth: 180 }, { prop: 'merchantName', label: '商家', sortable: false, minWidth: 150 }, { prop: 'period', label: '月份', minWidth: 90 },
    { prop: 'orderCount', label: '订单数', minWidth: 80 }, { prop: 'grossAmount', label: '核销总额', minWidth: 100 }, { prop: 'commissionAmount', label: '服务费', minWidth: 90 },
    { prop: 'netAmount', label: '应结金额', minWidth: 100 }, { prop: 'status', label: '状态', dict: 'gd_settle_status', minWidth: 80 }, { prop: 'payTime', label: '打款时间', minWidth: 160 }
  ],
  detail: [
    { prop: 'settleNo', label: '结算单号' }, { prop: 'merchantName', label: '商家' }, { prop: 'settleAccount', label: '结算账户' }, { prop: 'period', label: '月份' },
    { prop: 'orderCount', label: '订单数' }, { prop: 'grossAmount', label: '核销总额' }, { prop: 'commissionAmount', label: '平台服务费' }, { prop: 'netAmount', label: '应结金额' },
    { prop: 'status', label: '状态', dict: 'gd_settle_status' }, { prop: 'payTime', label: '打款时间' }, { prop: 'payRemark', label: '打款备注', long: true }, { prop: 'createTime', label: '生成时间' }
  ],
  actions: [
    { label: '确认打款', perm: 'gd:settlement:pay', type: 'success', show: r => r.status === 0, click: async (r, c) => {
      const { value } = await ElMessageBox.prompt(`向【${r.merchantName}】打款 ¥${r.netAmount}（账户：${r.settleAccount || '未填写'}），可填写流水号备注：`, '确认打款', { closeOnClickModal: false })
      const res = await c.put('/admin/gd/settlement/pay/' + r.id, { remark: value }); ElMessage.success(res.msg); c.load() } }
  ]
}
</script>
