<template>
  <CrudPage :config="config" />
</template>

<script setup>
import CrudPage from '@/components/CrudPage.vue'

const ACT_MAP = {
  PIN: '专区置顶', PIN_GLOBAL: '全站置顶', UNPIN: '取消置顶',
  SINK: '沉底', UNSINK: '取消沉底', ESSENCE: '加精', UNESSENCE: '取消加精',
  LOCK: '锁评', UNLOCK: '解锁评论', DELETE_POST: '删帖/屏蔽', DELETE_SELF: '作者自删',
  RESTORE_POST: '恢复帖子', DELETE_COMMENT: '删评论', MUTE: '专区禁言', UNMUTE: '解除禁言',
  SET_MOD: '版主任免', REPORT: '⚠️用户举报'
}

const config = {
  title: '版主审计日志', api: '/admin/gd/forumModLog', perm: 'gd:forumModLog', noAdd: true, noEdit: true, noDelete: true,
  help: '只读防篡改账本：完整留痕版主与平台管理员的全部置顶、沉底、加精、删帖、禁言、任免操作，以及用户提交的违规举报（action=REPORT）。',
  search: [
    { prop: 'action', label: '动作', type: 'select', options: Object.entries(ACT_MAP).map(([value, label]) => ({ label, value })) },
    { prop: 'operatorType', label: '来源', type: 'select', options: [{ label: '专区版主', value: 'mod' }, { label: '平台后台', value: 'admin' }, { label: '用户/举报', value: 'user' }] }
  ],
  columns: [
    { prop: 'id', label: 'ID', minWidth: 58 },
    { prop: 'zoneName', label: '专区', sortable: false, minWidth: 120 },
    { prop: 'operatorName', label: '操作人', sortable: false, minWidth: 110 },
    { prop: 'operatorType', label: '来源', minWidth: 78, formatter: r => ({ mod: '版主', admin: '后台', user: '用户' }[r.operatorType] || r.operatorType) },
    { prop: 'action', label: '动作', minWidth: 110, formatter: r => ACT_MAP[r.action] || r.action },
    { prop: 'targetType', label: '对象', minWidth: 72 },
    { prop: 'targetId', label: '对象ID', minWidth: 74 },
    { prop: 'reason', label: '原因 / 举报说明', minWidth: 260, showOverflowTooltip: true },
    { prop: 'createTime', label: '时间', minWidth: 152 }
  ]
}
</script>
