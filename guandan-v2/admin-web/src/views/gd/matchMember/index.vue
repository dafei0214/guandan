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
  title: '报名记录', api: '/admin/gd/matchMember', perm: 'gd:matchMember', noAdd: true, noEdit: true,
  search: [{ prop: 'matchId', label: '约局', type: 'match' }, { prop: 'memberId', label: '会员', type: 'member' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_join_status' }, { prop: 'createTime', label: '报名时间', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'matchTitle', label: '约局', sortable: false, minWidth: 180 }, { prop: 'matchId', label: '约局ID' },
    { prop: 'memberName', label: '会员', sortable: false }, { prop: 'memberId', label: '会员ID' }, { prop: 'status', label: '状态', dict: 'gd_join_status' }, { prop: 'attend', label: '到场', dict: 'gd_attend_status' }, { prop: 'result', label: '战绩', dict: 'gd_match_result' }, { prop: 'resultPoints', label: '战绩积分' }, { prop: 'createTime', label: '报名时间', minWidth: 160 }
  ]
}
</script>
