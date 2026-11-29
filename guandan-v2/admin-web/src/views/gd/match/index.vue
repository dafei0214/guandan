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
  title: '约局', api: '/admin/gd/match', perm: 'gd:match', importable: false, nameField: 'title',
  help: '用户在H5“约搭子”大厅发起约局。人满后系统自动通过微信订阅消息通知发起人和全部参与者。平台也可在此发布官方约局。',
  search: [
    { prop: 'title', label: '标题' }, { prop: 'baseId', label: '基地', type: 'base' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_match_status' },
    { prop: 'startTime', label: '开局日期', type: 'daterange' }, { prop: 'creatorId', label: '发起人', type: 'member' }, { prop: 'levelLimit', label: '段位要求', type: 'dict', dict: 'gd_rank_level' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'title', label: '标题', link: true, minWidth: 150 }, { prop: 'baseName', label: '基地', sortable: false, minWidth: 160 },
    { prop: 'startTime', label: '开局时间', minWidth: 160 }, { prop: 'joinedCount', label: '人数', formatter: r => `${r.joinedCount}/${r.maxPlayers}`, minWidth: 70 },
    { prop: 'levelLimit', label: '段位要求', dict: 'gd_rank_level', minWidth: 90 }, { prop: 'creatorName', label: '发起人', sortable: false },
    { prop: 'status', label: '状态', dict: 'gd_match_status', minWidth: 80 }, { prop: 'fullNotified', label: '满员通知', dict: 'sys_yes_no', minWidth: 90 }, { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'title', label: '标题', required: true }, { prop: 'baseId', label: '基地', type: 'base', required: true },
    { prop: 'startTime', label: '开局时间', type: 'datetime', required: true }, { prop: 'duration', label: '预计时长(小时)', type: 'number', min: 1, max: 12 },
    { prop: 'maxPlayers', label: '人数上限', type: 'number', min: 2, max: 16, lockOnEdit: true, help: '掼蛋标准为4人一桌，可设置多桌（如8人）' },
    { prop: 'levelLimit', label: '段位要求', type: 'dict', dict: 'gd_rank_level' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_match_status', editOnly: true },
    { prop: 'description', label: '约局说明', type: 'textarea' }
  ],
  detail: [
    { prop: 'id', label: 'ID' }, { prop: 'title', label: '标题' }, { prop: 'baseName', label: '基地' }, { prop: 'startTime', label: '开局时间' },
    { prop: 'duration', label: '预计时长(小时)' }, { prop: 'joinedCount', label: '人数', formatter: r => `${r.joinedCount}/${r.maxPlayers}` },
    { prop: 'levelLimit', label: '段位要求', dict: 'gd_rank_level' }, { prop: 'creatorName', label: '发起人' }, { prop: 'status', label: '状态', dict: 'gd_match_status' },
    { prop: 'fullNotified', label: '已发满员通知', dict: 'sys_yes_no' }, { prop: 'description', label: '说明', long: true },
    { prop: 'players', label: '参与者', long: true, formatter: r => (r.players || []).map(p => p.nickname).join('、') || '暂无' }
  ],
  defaults: { maxPlayers: 4, duration: 3 },
  actions: [
    { label: '取消约局', perm: 'gd:match:edit', type: 'danger', show: r => r.status <= 1, click: async (r, c) => {
      const { value } = await ElMessageBox.prompt('请填写取消原因（将通知全部参与者）', '取消约局', { inputValue: '基地临时安排调整', closeOnClickModal: false })
      const res = await c.put('/admin/gd/match/cancel/' + r.id + '?reason=' + encodeURIComponent(value || '')); ElMessage.success(res.msg); c.load() } }
  ]
}
</script>
