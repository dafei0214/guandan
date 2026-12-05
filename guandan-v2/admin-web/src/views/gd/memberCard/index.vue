<template>
  <CrudPage ref="crud" :config="config">
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()

const config = {
  title: '会员持卡', api: '/admin/gd/memberCard', perm: 'gd:memberCard', noAdd: true, nameField: 'cardNo',
  help: '会员卡由开卡订单支付后自动生成。剩余次数按基地维度核销；可在此“后台扣次”、“调整次数”（补发/扣回，留痕）或冻结；基地馆长仅能看到本基地的持卡。\n续费提醒：剩余次数 ≤ 设定值或距到期不足设定天数时，“会员卡续费提醒”任务每天 10:00 给会员发一次站内信与订阅消息（参数配置 → 续费提醒）。补次后会重新提醒。',
  search: [
    { prop: 'cardNo', label: '卡号' }, { prop: 'memberId', label: '会员', type: 'member' }, { prop: 'baseId', label: '适用基地', type: 'base' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'gd_card_status' }, { prop: 'cardName', label: '卡名称' }, { prop: 'expireTime', label: '到期时间', type: 'daterange' }
  ],
  columns: [
    { prop: 'cardNo', label: '卡号', link: true, minWidth: 170 }, { prop: 'memberName', label: '会员', sortable: false }, { prop: 'cardName', label: '卡名称' },
    { prop: 'baseName', label: '适用基地', sortable: false, minWidth: 150 }, { prop: 'totalTimes', label: '总次数', minWidth: 80 }, { prop: 'remainTimes', label: '剩余次数', minWidth: 90 },
    { prop: 'expireTime', label: '到期时间', minWidth: 160 }, { prop: 'status', label: '状态', dict: 'gd_card_status', minWidth: 80 },
    { prop: 'remindLow', label: '续费提醒', sortable: false, minWidth: 130, formatter: r => [r.remindLow ? '次数不足' : '', r.remindExpire ? '即将到期' : ''].filter(Boolean).join('、') || '-' },
    { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'remainTimes', label: '剩余次数', type: 'number', help: '直接修改会跳过核销记录，建议使用“后台扣次”' },
    { prop: 'expireTime', label: '到期时间', type: 'datetime' }, { prop: 'status', label: '状态', type: 'radio', dict: 'gd_card_status', span: 24 }
  ],
  actions: [
    { label: '后台扣次', perm: 'gd:memberCard:verify', show: r => r.status === 0, click: async (r, c) => {
      const { value } = await ElMessageBox.prompt(`【${r.memberName}】${r.cardName}，剩余 ${r.remainTimes} 次。请输入扣减次数：`, '后台扣次', {
        inputValue: '1', inputPattern: /^[1-9]\d*$/, inputErrorMessage: '请输入正整数', closeOnClickModal: false })
      const res = await c.post('/admin/gd/memberCard/verify', { memberCardId: r.id, times: Number(value), remark: '后台扣次' })
      ElMessage.success(res.msg); c.load() } },
    { label: '调整次数', perm: 'gd:memberCard:adjust', click: async (r, c) => {
      const { value } = await ElMessageBox.prompt(`【${r.memberName}】${r.cardName}，当前剩余 ${r.remainTimes}/${r.totalTimes} 次。请输入调整量（正数补发、负数扣回）：`, '调整次数', {
        inputValue: '1', inputPattern: /^-?[1-9]\d*$/, inputErrorMessage: '请输入非零整数', closeOnClickModal: false })
      const { value: reason } = await ElMessageBox.prompt('请输入调整原因（将记入备注并通知会员）：', '调整原因', {
        inputPattern: /\S+/, inputErrorMessage: '请填写原因', closeOnClickModal: false })
      const res = await c.post('/admin/gd/memberCard/adjust', { memberCardId: r.id, delta: Number(value), reason })
      ElMessage.success(res.msg); c.load() } }
  ]
}
</script>
