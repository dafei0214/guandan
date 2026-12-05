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
  title: '奖励记录',
  api: '/admin/gd/promoReward',
  perm: 'gd:promoReward',
  nameField: 'orderNo',
  noAdd: true,
  noEdit: true,
  noDelete: true,
  help: '每笔推广奖励按 (订单号, 受益人, 奖励类型) 唯一幂等。注册奖励立即入账；消费奖励满锁定期（默认7天）且未退款由定时任务自动入账。退款或手工冲正时若余额不足记为负数，由后续奖励抵扣。',
  search: [
    { prop: 'orderNo', label: '业务单号' },
    { prop: 'bizType', label: '奖励类型', type: 'dict', dict: 'gd_promo_biz_type' },
    { prop: 'roleType', label: '受益角色', type: 'dict', dict: 'gd_promo_role' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'gd_promo_reward_status' },
    { prop: 'beneficiaryId', label: '受益人', type: 'member' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 58 },
    { prop: 'orderNo', label: '业务单号', link: true, minWidth: 165 },
    { prop: 'bizType', label: '类型', dict: 'gd_promo_biz_type', minWidth: 84 },
    { prop: 'sourceName', label: '来源会员', sortable: false, minWidth: 96 },
    { prop: 'beneficiaryName', label: '受益人', sortable: false, minWidth: 96 },
    { prop: 'roleType', label: '受益角色', dict: 'gd_promo_role', minWidth: 88 },
    { prop: 'orderAmount', label: '实付', type: 'money', minWidth: 78 },
    { prop: 'beans', label: '掼豆', minWidth: 68 },
    { prop: 'ruleVersion', label: '版本', minWidth: 78 },
    { prop: 'status', label: '状态', dict: 'gd_promo_reward_status', minWidth: 80 },
    { prop: 'settleTime', label: '预计入账', minWidth: 148 }
  ],
  toolbar: [
    {
      label: '结算到期奖励',
      icon: 'Finished',
      perm: 'gd:promoReward:edit',
      click: async () => {
        const res = await post('/admin/gd/promoReward/settle-due')
        ElMessage.success(res.msg)
        crud.value.load()
      }
    }
  ],
  actions: [
    {
      label: '立即入账',
      type: 'success',
      perm: 'gd:promoReward:edit',
      show: r => r.status === 0,
      click: async (r, ctx) => {
        await ElMessageBox.confirm(`确认立即向【${r.beneficiaryName}】发放 ${r.beans} 掼豆？`, '提前入账', { closeOnClickModal: false })
        const res = await post(`/admin/gd/promoReward/${r.id}/settle`)
        ElMessage.success(res.msg); ctx.load()
      }
    },
    {
      label: '冲正',
      type: 'danger',
      perm: 'gd:promoReward:edit',
      show: r => r.status !== 2,
      click: async (r, ctx) => {
        const { value } = await ElMessageBox.prompt(`冲回【${r.beneficiaryName}】的 ${r.beans} 掼豆（已入账的将扣回，不足记负数）`, '手工冲正', {
          inputPlaceholder: '请输入冲正原因', closeOnClickModal: false
        })
        const res = await post(`/admin/gd/promoReward/${r.id}/reverse`, { reason: value || '运营手工冲正' })
        ElMessage.success(res.msg); ctx.load()
      }
    }
  ]
}
</script>
