<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { post } from '@/api/request'

const crud = ref()
async function blockMsg(r) {
  await ElMessageBox.confirm('确认将该条聊天消息替换为系统合规屏蔽提示？', '屏蔽违规消息', { type: 'warning' })
  const res = await post(`/admin/gd/imMsg/${r.id}/block`)
  ElMessage.success(res.msg)
  crud.value?.load?.()
}

const config = {
  title: '聊天合规审计', api: '/admin/gd/imMsg', perm: 'gd:imMsg', noAdd: true, noEdit: true,
  help: '对私聊、陌生人私信及群聊消息进行涉赌/反作弊/广告合规巡检；发现违规消息可一键屏蔽替换。发送前均已自动经过 ComplianceService 敏感词拦截。',
  search: [
    { prop: 'convId', label: '会话ID' },
    { prop: 'content', label: '内容关键词' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'gd_im_msg_status' }
  ],
  columns: [
    { prop: 'id', label: 'ID', minWidth: 58 },
    { prop: 'convId', label: '会话', minWidth: 64 },
    { prop: 'msgSeq', label: '序号', minWidth: 60 },
    { prop: 'senderName', label: '发送人', sortable: false, minWidth: 100 },
    { prop: 'msgType', label: '类型', minWidth: 74, formatter: r => ({ 1: '文本', 2: '图片', 4: '卡片', 5: '系统' }[r.msgType] || '文本') },
    { prop: 'content', label: '消息内容', link: true, minWidth: 300, showOverflowTooltip: true },
    { prop: 'status', label: '状态', dict: 'gd_im_msg_status', minWidth: 82 },
    { prop: 'createTime', label: '发送时间', minWidth: 152 }
  ],
  actions: [
    { label: '屏蔽', perm: 'gd:imMsg:edit', show: r => r.status === 0 && r.msgType !== 5, click: blockMsg }
  ]
}
</script>
