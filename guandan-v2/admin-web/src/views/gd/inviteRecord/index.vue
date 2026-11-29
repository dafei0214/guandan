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
  title: '邀请记录', api: '/admin/gd/inviteRecord', perm: 'gd:inviteRecord', noAdd: true, noEdit: true,
  search: [{ prop: 'inviterId', label: '邀请人', type: 'member' }, { prop: 'inviteeId', label: '被邀请人', type: 'member' }, { prop: 'rewardStatus', label: '奖励状态', type: 'dict', dict: 'gd_reward_status' }, { prop: 'createTime', label: '邀请时间', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'inviterName', label: '邀请人', sortable: false }, { prop: 'inviteeName', label: '被邀请人', sortable: false },
    { prop: 'rewardStatus', label: '奖励状态', dict: 'gd_reward_status' }, { prop: 'remark', label: '说明', minWidth: 240 }, { prop: 'createTime', label: '邀请时间', minWidth: 160 }
  ]
}
</script>
