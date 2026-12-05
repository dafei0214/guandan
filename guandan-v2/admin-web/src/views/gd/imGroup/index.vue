<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { post } from '@/api/request'

const crud = ref()
async function toggleMuteAll(r) {
  const on = r.muteAll !== 1
  const res = await post(`/admin/gd/imGroup/${r.id}/mute-all?on=${on}`)
  ElMessage.success(res.msg)
  crud.value?.load?.()
}
async function dismiss(r) {
  await ElMessageBox.confirm(`确认强制解散群组「${r.name}」？解散后成员将无法继续发送消息。`, '解散群组', { type: 'warning' })
  const res = await post(`/admin/gd/imGroup/${r.id}/dismiss`)
  ElMessage.success(res.msg)
  crud.value?.load?.()
}

const config = {
  title: '群组管理', api: '/admin/gd/imGroup', perm: 'gd:imGroup', nameField: 'name', noAdd: true,
  help: '统一监管 4 类牌友群组（自建群 / 约局临时群 / 俱乐部官方群 / 赛事交流群），支持一键全员禁言与违规群解散。',
  search: [
    { prop: 'name', label: '群名称' },
    { prop: 'groupType', label: '群类型', type: 'dict', dict: 'gd_im_group_type' },
    { prop: 'inviteCode', label: '邀请码' }
  ],
  columns: [
    { prop: 'id', label: 'ID', minWidth: 56 },
    { prop: 'name', label: '群名称', link: true, minWidth: 180 },
    { prop: 'groupType', label: '类型', dict: 'gd_im_group_type', minWidth: 108 },
    { prop: 'ownerName', label: '群主', sortable: false, minWidth: 100 },
    { prop: 'inviteCode', label: '邀请码', minWidth: 96 },
    { prop: 'memberCount', label: '人数', minWidth: 80, formatter: r => `${r.memberCount || 0}/${r.maxMembers || 200}` },
    { prop: 'muteAll', label: '全员禁言', minWidth: 82, formatter: r => r.muteAll ? '已禁言' : '正常' },
    { prop: 'status', label: '状态', minWidth: 74, formatter: r => r.status === 1 ? '已解散' : '正常' },
    { prop: 'createTime', label: '创建时间', minWidth: 152 }
  ],
  form: [
    { prop: 'name', label: '群名称', required: true, maxlength: 80 },
    { prop: 'maxMembers', label: '人数上限', type: 'number', min: 10, max: 2000 },
    { prop: 'joinMode', label: '入群方式', type: 'radio', options: [{ label: '自由加入', value: 0 }, { label: '仅邀请码', value: 1 }] },
    { prop: 'muteAll', label: '全员禁言', type: 'radio', options: [{ label: '否', value: 0 }, { label: '是', value: 1 }] },
    { prop: 'notice', label: '群公告', type: 'textarea', rows: 4, span: 24, maxlength: 500 }
  ],
  actions: [
    { label: '禁言切换', perm: 'gd:imGroup:edit', show: r => r.status !== 1, click: toggleMuteAll },
    { label: '解散', perm: 'gd:imGroup:edit', show: r => r.status !== 1, click: dismiss }
  ]
}
</script>
