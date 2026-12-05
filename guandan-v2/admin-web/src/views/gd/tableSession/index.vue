<template>
  <CrudPage ref="crud" :config="config" />
</template>
<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { post } from '@/api/request'

const crud = ref()
async function doExtend(r) {
  await ElMessageBox.confirm(`为【${r.tableName}】续时 60 分钟？系统将自动按最优折重新计价。`, '开台续时')
  const res = await post(`/admin/gd/tableSession/${r.id}/extend`, { addMinutes: 60 })
  ElMessage.success(res.msg || '续时成功'); crud.value?.load?.()
}
async function doSettle(r) {
  await ElMessageBox.confirm(`确认结账【${r.tableName}】？应收 ¥${Number(r.payAmount || 0).toFixed(2)}（将按模拟微信渠道入统一支付流水）。`, '确认结账', { type: 'success' })
  const res = await post(`/admin/gd/tableSession/${r.id}/settle`, { payMethod: 'MOCK_WX' })
  ElMessage.success(res.msg || '结账完成'); crud.value?.load?.()
}

const ZONE = { HALL: '散客区', VIP_ZONE: '会员区', ROOM: '独立包间' }
const config = {
  title: '门店开台收银', api: '/admin/gd/tableSession', perm: 'gd:tableSession', noAdd: true, noDelete: true,
  help: 'BP §6.3 门店标准四动作：到店选桌、开台计时、续时、点茶加单、银票/余额/不限次场馆卡一键结账（馆长账号自动隔离至本基地）。',
  search: [
    { prop: 'sessionNo', label: '开台单号' },
    { prop: 'sceneZone', label: '区域', type: 'select', options: [{ label: '散客区', value: 'HALL' }, { label: '会员区', value: 'VIP_ZONE' }, { label: '独立包间', value: 'ROOM' }] },
    { prop: 'status', label: '状态', type: 'dict', dict: 'gd_table_sess_st' }
  ],
  columns: [
    { prop: 'sessionNo', label: '单号', minWidth: 148 },
    { prop: 'baseName', label: '基地', sortable: false, minWidth: 150, showOverflowTooltip: true },
    { prop: 'tableName', label: '赛台/包间', minWidth: 126 },
    { prop: 'sceneZone', label: '区域', minWidth: 80, formatter: r => ZONE[r.sceneZone] || r.sceneZone },
    { prop: 'memberName', label: '会员', sortable: false, minWidth: 86 },
    { prop: 'bookedMinutes', label: '时长(分)', minWidth: 76 },
    { prop: 'tableAmount', label: '台费', type: 'money', minWidth: 78 },
    { prop: 'teaAmount', label: '茶水', type: 'money', minWidth: 74 },
    { prop: 'discountAmount', label: '最优折减免', type: 'money', minWidth: 88 },
    { prop: 'payAmount', label: '应收/实付', type: 'money', minWidth: 88 },
    { prop: 'payMethod', label: '方式', minWidth: 86 },
    { prop: 'lockerNote', label: '牌具寄存', minWidth: 100, showOverflowTooltip: true },
    { prop: 'status', label: '状态', dict: 'gd_table_sess_st', minWidth: 78 },
    { prop: 'startTime', label: '开台时间', minWidth: 148 }
  ],
  actions: [
    { label: '+1h续时', perm: 'gd:tableSession:edit', show: r => r.status === 0, click: doExtend },
    { label: '结账', type: 'success', perm: 'gd:tableSession:settle', show: r => r.status === 0, click: doSettle }
  ]
}
</script>
