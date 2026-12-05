<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { post } from '@/api/request'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const ST = { 0: '生效中', 1: '草稿', 2: '已归档' }

const config = {
  title: '奖励规则',
  api: '/admin/gd/promoRule',
  perm: 'gd:promoRule',
  nameField: 'version',
  help: '推广奖励规则按版本号管理，币种统一为【掼豆】（仅可兑换优惠券，不可提现）。每条奖励记录均固化当时生效的版本号，修改或发布新版本不影响历史记录。',
  search: [
    { prop: 'version', label: '版本号' },
    { prop: 'name', label: '规则名称' },
    { prop: 'status', label: '状态', type: 'select', options: [{ label: '生效中', value: 0 }, { label: '草稿', value: 1 }, { label: '已归档', value: 2 }] }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 58 },
    { prop: 'version', label: '版本号', link: true, minWidth: 92 },
    { prop: 'name', label: '规则名称', minWidth: 165 },
    { prop: 'newUserBeans', label: '新人豆', minWidth: 70 },
    { prop: 'memberRegBeans', label: '会员注册', minWidth: 78 },
    { prop: 'memberFirstBeans', label: '会员首单', minWidth: 78 },
    { prop: 'memberOrderRate', label: '会员%', minWidth: 68 },
    { prop: 'agentRegBeans', label: '代理注册', minWidth: 78 },
    { prop: 'agentFirstBeans', label: '代理首单', minWidth: 78 },
    { prop: 'agentOrderRate', label: '代理%', minWidth: 68 },
    { prop: 'regionOrderRate', label: '区域%', minWidth: 68 },
    { prop: 'settleDays', label: '入账天', minWidth: 68 },
    { prop: 'status', label: '状态', minWidth: 78, formatter: r => ST[r.status] || '-' }
  ],
  form: [
    { prop: 'version', label: '版本号', required: true, lockOnEdit: true, placeholder: '如：V2026.2' },
    { prop: 'name', label: '规则名称', required: true },
    { prop: 'newUserBeans', label: '新人注册(豆)', type: 'number', required: true },
    { prop: 'memberRegBeans', label: '会员直推注册(豆)', type: 'number', required: true },
    { prop: 'memberFirstBeans', label: '会员直推首单(豆)', type: 'number', required: true },
    { prop: 'memberOrderRate', label: '会员消费比例(%)', type: 'number', required: true },
    { prop: 'agentRegBeans', label: '代理直推注册(豆)', type: 'number', required: true },
    { prop: 'agentFirstBeans', label: '代理直推首单(豆)', type: 'number', required: true },
    { prop: 'agentOrderRate', label: '代理消费比例(%)', type: 'number', required: true },
    { prop: 'regionRegBeans', label: '区域注册奖励(豆)', type: 'number', required: true },
    { prop: 'regionFirstBeans', label: '区域首单奖励(豆)', type: 'number', required: true },
    { prop: 'regionOrderRate', label: '区域消费比例(%)', type: 'number', required: true },
    { prop: 'settleDays', label: '入账等待天数', type: 'number', required: true },
    { prop: 'remark', label: '说明', type: 'textarea' }
  ],
  defaults: {
    newUserBeans: 20, memberRegBeans: 20, memberFirstBeans: 50, memberOrderRate: 5,
    agentRegBeans: 30, agentFirstBeans: 80, agentOrderRate: 10,
    regionRegBeans: 5, regionFirstBeans: 20, regionOrderRate: 3, settleDays: 7, status: 1
  },
  actions: [
    {
      label: '发布生效',
      type: 'success',
      perm: 'gd:promoRule:edit',
      show: r => r.status !== 0,
      click: async (r, ctx) => {
        await ElMessageBox.confirm(`确认发布【${r.version}】为当前唯一生效规则？原生效版本将自动归档。`, '发布规则', { closeOnClickModal: false })
        const res = await post(`/admin/gd/promoRule/${r.id}/publish`)
        ElMessage.success(res.msg); ctx.load()
      }
    }
  ]
}
</script>
