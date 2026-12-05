<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const config = {
  title: '组织成员',
  api: '/admin/gd/orgMember',
  perm: 'gd:orgMember',
  nameField: 'memberName',
  help: '维护俱乐部/连锁门店下属成员的角色（负责人/管理员/正式成员）与加入状态。',
  search: [
    { prop: 'orgId', label: '所属组织', type: 'org' },
    { prop: 'memberId', label: '会员', type: 'member' },
    { prop: 'orgRole', label: '角色', type: 'dict', dict: 'gd_org_role' },
    { prop: 'joinStatus', label: '状态', type: 'dict', dict: 'gd_org_join_status' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 },
    { prop: 'orgName', label: '所属组织', sortable: false, link: true, minWidth: 180 },
    { prop: 'memberName', label: '会员昵称', sortable: false, link: true, minWidth: 120 },
    { prop: 'orgRole', label: '组织角色', dict: 'gd_org_role', minWidth: 100 },
    { prop: 'joinStatus', label: '加入状态', dict: 'gd_org_join_status', minWidth: 96 },
    { prop: 'remark', label: '备注', minWidth: 180 },
    { prop: 'createTime', label: '加入时间', minWidth: 160 }
  ],
  form: [
    { prop: 'orgId', label: '所属组织', type: 'org', required: true },
    { prop: 'memberId', label: '会员', type: 'member', required: true },
    { prop: 'orgRole', label: '组织角色', type: 'radio', dict: 'gd_org_role', required: true },
    { prop: 'joinStatus', label: '加入状态', type: 'radio', dict: 'gd_org_join_status', required: true },
    { prop: 'remark', label: '备注', type: 'textarea' }
  ],
  defaults: { orgRole: 3, joinStatus: 1 }
}
</script>
