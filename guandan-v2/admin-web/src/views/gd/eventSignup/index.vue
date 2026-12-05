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
  title: '赛事报名', api: '/admin/gd/eventSignup', perm: 'gd:eventSignup', importable: true,
  search: [{ prop: 'eventId', label: '赛事', type: 'event' }, { prop: 'memberId', label: '会员', type: 'member' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_join_status' }, { prop: 'teamName', label: '队名' }, { prop: 'partnerStatus', label: '搭档状态', type: 'dict', dict: 'gd_partner_status' }, { prop: 'createTime', label: '报名时间', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'eventName', label: '赛事', sortable: false, minWidth: 200 }, { prop: 'memberName', label: '会员', sortable: false },
    { prop: 'teamName', label: '队名' }, { prop: 'partnerName', label: '搭档', sortable: false }, { prop: 'partnerStatus', label: '搭档状态', dict: 'gd_partner_status', minWidth: 90 },
    { prop: 'phone', label: '电话', minWidth: 120 }, { prop: 'status', label: '状态', dict: 'gd_join_status' }, { prop: 'createTime', label: '报名时间', minWidth: 160 }
  ],
  form: [
    { prop: 'eventId', label: '赛事', type: 'event', required: true, lockOnEdit: true }, { prop: 'memberId', label: '会员', type: 'member', required: true, lockOnEdit: true },
    { prop: 'teamName', label: '队名' }, { prop: 'phone', label: '电话' }, { prop: 'status', label: '状态', type: 'radio', dict: 'gd_join_status' }
  ],
  defaults: { status: 0 }
}
</script>
