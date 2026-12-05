<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const config = {
  title: '掼豆流水', api: '/admin/gd/beanLog', perm: 'gd:beanLog', addText: '调整掼豆', noEdit: true, noDelete: true,
  help: '掼豆是签到与任务奖励，独立于段位积分，只能在 H5“签到与掼豆”中兑换优惠券（模板设置“掼豆兑换价”），不可转让、不可提现。\n签到与各任务的奖励数、每日上限在“参数配置 → 掼豆”中调整。',
  search: [{ prop: 'memberId', label: '会员', type: 'member' }, { prop: 'sourceType', label: '来源', type: 'dict', dict: 'gd_bean_source' }, { prop: 'remark', label: '说明' }, { prop: 'createTime', label: '时间', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'memberName', label: '会员', sortable: false },
    { prop: 'changeBeans', label: '变动', minWidth: 80, formatter: r => (r.changeBeans > 0 ? '+' : '') + r.changeBeans },
    { prop: 'afterBeans', label: '变动后', minWidth: 80 }, { prop: 'sourceType', label: '来源', dict: 'gd_bean_source', minWidth: 100 },
    { prop: 'remark', label: '说明', minWidth: 260 }, { prop: 'createBy', label: '操作人' }, { prop: 'createTime', label: '时间', minWidth: 160 }
  ],
  form: [
    { prop: 'memberId', label: '会员', type: 'member', required: true, span: 24 },
    { prop: 'changeBeans', label: '调整数量', type: 'number', required: true, min: -100000, max: 100000, help: '正数发放、负数扣回；扣回后余额不能小于 0' },
    { prop: 'remark', label: '调整原因', type: 'textarea', required: true }
  ]
}
</script>
