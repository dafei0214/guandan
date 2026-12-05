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
  title: '风控记录',
  api: '/admin/gd/promoRisk',
  perm: 'gd:promoRisk',
  nameField: 'ruleCode',
  noAdd: true,
  noEdit: true,
  noDelete: true,
  help: '自动记录自邀拦截（SELF_INVITE）、循环关系（CYCLE）、同 IP 高频注册（IP_BURST）、日/月奖励上限截断及支付后 2 小时内快速退款事件。',
  search: [
    { prop: 'ruleCode', label: '规则编码', type: 'dict', dict: 'gd_promo_risk_code' },
    { prop: 'handled', label: '处理状态', type: 'dict', dict: 'gd_promo_risk_handled' },
    { prop: 'memberId', label: '会员', type: 'member' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 },
    { prop: 'memberName', label: '关联会员', link: true, sortable: false, minWidth: 105 },
    { prop: 'ruleCode', label: '命中规则', dict: 'gd_promo_risk_code', minWidth: 110 },
    { prop: 'detail', label: '命中详情', minWidth: 260 },
    { prop: 'handled', label: '处理状态', dict: 'gd_promo_risk_handled', minWidth: 96 },
    { prop: 'remark', label: '处置备注', minWidth: 150 },
    { prop: 'createTime', label: '命中时间', minWidth: 152 }
  ],
  actions: [
    {
      label: '标记拦截',
      type: 'warning',
      perm: 'gd:promoRisk:edit',
      show: r => r.handled === 0,
      click: async (r, ctx) => {
        const { value } = await ElMessageBox.prompt('请输入处置说明', '标记已拦截处置', { closeOnClickModal: false })
        await post(`/admin/gd/promoRisk/${r.id}/handle`, { handled: 2, remark: value || '人工核验已拦截' })
        ElMessage.success('已处置'); ctx.load()
      }
    },
    {
      label: '忽略',
      perm: 'gd:promoRisk:edit',
      show: r => r.handled === 0,
      click: async (r, ctx) => {
        const { value } = await ElMessageBox.prompt('请输入忽略原因', '忽略风控', { closeOnClickModal: false })
        await post(`/admin/gd/promoRisk/${r.id}/handle`, { handled: 1, remark: value || '核验正常，忽略' })
        ElMessage.success('已忽略'); ctx.load()
      }
    }
  ]
}
</script>
