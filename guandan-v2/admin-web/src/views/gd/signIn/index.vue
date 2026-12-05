<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const config = {
  title: '签到记录', api: '/admin/gd/signIn', perm: 'gd:signIn', noAdd: true, noEdit: true, noDelete: true,
  help: '会员每天可在 H5 签到一次获得掼豆，连续签到满一个周期当天额外奖励，断签后重新计算。',
  search: [{ prop: 'memberId', label: '会员', type: 'member' }, { prop: 'signDate', label: '签到日期', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', minWidth: 70 }, { prop: 'memberName', label: '会员', sortable: false }, { prop: 'signDate', label: '签到日期', minWidth: 120 },
    { prop: 'streak', label: '连续天数', minWidth: 90 }, { prop: 'beans', label: '获得掼豆', minWidth: 90 }, { prop: 'createTime', label: '签到时间', minWidth: 160 }
  ]
}
</script>
