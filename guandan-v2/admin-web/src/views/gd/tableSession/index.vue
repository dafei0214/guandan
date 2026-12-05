<template>
  <CrudPage ref="crud" :config="config" />
</template>
<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { post } from '@/api/request'

const crud = ref()
const PAY_LABELS = { SILVER: '银票', BALANCE: '储值余额', MOCK_WX: '模拟微信', CARD_FREE: '不限次卡免台费', WX: '微信支付' }
async function doExtend(r) {
  try {
    await ElMessageBox.confirm(`为【${r.tableName}】续时 60 分钟？系统将自动按最优折重新计价。`, '开台续时')
    const res = await post(`/admin/gd/tableSession/${r.id}/extend`, { addMinutes: 60 })
    ElMessage.success(res.msg || '续时成功'); crud.value?.load?.()
  } catch {}
}
async function doSettle(r) {
  try {
    const { value } = await ElMessageBox.prompt(
      `【${r.tableName}】应收 ¥${Number(r.payAmount || 0).toFixed(2)}。请输入结账方式：MOCK_WX（模拟微信）/ SILVER（扣银票）/ BALANCE（扣余额）`,
      '确认结账',
      { inputValue: 'MOCK_WX', inputValidator: v => ['MOCK_WX', 'SILVER', 'BALANCE'].includes(String(v || '').trim().toUpperCase()) || '仅支持 MOCK_WX / SILVER / BALANCE' }
    )
    const pm = String(value || 'MOCK_WX').trim().toUpperCase()
    const res = await post(`/admin/gd/tableSession/${r.id}/settle`, { payMethod: pm })
    ElMessage.success(res.msg || '结账完成'); crud.value?.load?.()
  } catch {}
}
async function doCancel(r) {
  try {
    await ElMessageBox.confirm(`确认取消【${r.tableName}】的进行中开台单（${r.sessionNo}）？取消后桌台将立即释放为空闲。`, '取消开台', { type: 'warning' })
    const res = await post(`/admin/gd/tableSession/${r.id}/cancel`)
    ElMessage.success(res.msg || '已取消开台'); crud.value?.load?.()
  } catch {}
}

const ZONE = { HALL: '散客区', VIP_ZONE: '会员区', ROOM: '独立包间' }
const config = {
  title: '门店开台收银', api: '/admin/gd/tableSession', perm: 'gd:tableSession', noAdd: true, noEdit: true, noDelete: true, actionWidth: 210,
  help: 'BP §6.3 门店标准四动作：到店选桌、开台计时、续时、点茶加单、银票/余额/不限次场馆卡一键结账（只读防篡改台账，馆长账号严格隔离至本基地）。',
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
    { prop: 'payMethod', label: '方式', minWidth: 96, formatter: r => PAY_LABELS[r.payMethod] || r.payMethod || '-' },
    { prop: 'lockerNote', label: '牌具寄存', minWidth: 100, showOverflowTooltip: true },
    { prop: 'status', label: '状态', dict: 'gd_table_sess_st', minWidth: 78 },
    { prop: 'startTime', label: '开台时间', minWidth: 148 }
  ],
  actions: [
    { label: '+1h续时', perm: 'gd:tableSession:edit', show: r => r.status === 0, click: doExtend },
    { label: '结账', type: 'success', perm: 'gd:tableSession:settle', show: r => r.status === 0, click: doSettle },
    { label: '取消', type: 'danger', perm: 'gd:tableSession:edit', show: r => r.status === 0, click: doCancel }
  ]
}
</script>
