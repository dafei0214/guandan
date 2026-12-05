<template>
  <CrudPage ref="crud" :config="config" />

  <el-dialog v-model="dlg.visible" :title="`帖子治理 · #${dlg.row?.id || ''}`" width="720px" draggable>
    <template v-if="dlg.row">
      <h3 style="margin:0 0 8px">{{ dlg.row.title }}</h3>
      <div class="meta">
        <el-tag size="small">{{ dlg.row.zoneName }}</el-tag>
        <span>作者：{{ dlg.row.authorName }}</span>
        <el-tag v-if="dlg.row.pinLevel === 2" size="small" type="danger">全站置顶</el-tag>
        <el-tag v-else-if="dlg.row.pinLevel === 1" size="small" type="warning">专区置顶</el-tag>
        <el-tag v-if="dlg.row.isEssence === 1" size="small" type="success">精华</el-tag>
        <el-tag v-if="dlg.row.isSunk === 1" size="small" type="info">已沉底</el-tag>
        <el-tag v-if="dlg.row.isLocked === 1" size="small" type="info">已锁评</el-tag>
      </div>
      <div class="body">{{ dlg.row.content }}</div>
      <el-input v-model="dlg.reason" placeholder="操作/屏蔽原因（写入版主审计日志并通知作者）" maxlength="160" style="margin:12px 0" />
      <div v-if="hasPerm('gd:forumPost:edit')" class="ops">
        <el-button size="small" type="danger" plain @click="act(dlg.row.pinLevel === 2 ? 'UNPIN' : 'PIN_GLOBAL')">{{ dlg.row.pinLevel === 2 ? '取消全站置顶' : '全站置顶' }}</el-button>
        <el-button size="small" type="warning" plain @click="act(dlg.row.pinLevel === 1 ? 'UNPIN' : 'PIN')">{{ dlg.row.pinLevel === 1 ? '取消专区置顶' : '专区置顶' }}</el-button>
        <el-button size="small" type="info" plain @click="act(dlg.row.isSunk === 1 ? 'UNSINK' : 'SINK')">{{ dlg.row.isSunk === 1 ? '取消沉底' : '沉底' }}</el-button>
        <el-button size="small" type="success" plain @click="act(dlg.row.isEssence === 1 ? 'UNESSENCE' : 'ESSENCE')">{{ dlg.row.isEssence === 1 ? '取消加精' : '加精(+20豆)' }}</el-button>
        <el-button size="small" plain @click="act(dlg.row.isLocked === 1 ? 'UNLOCK' : 'LOCK')">{{ dlg.row.isLocked === 1 ? '解锁评论' : '锁定评论' }}</el-button>
        <el-button v-if="dlg.row.status === 0" size="small" type="danger" @click="act('DELETE_POST')">平台屏蔽/删帖</el-button>
        <el-button v-else size="small" type="primary" @click="act('RESTORE_POST')">恢复正常</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { get, post } from '@/api/request'
import { hasPerm } from '@/utils/perm'

const crud = ref()
const zones = reactive([])
get('/admin/gd/forumZone/list').then(r => {
  const rows = Array.isArray(r.data) ? r.data : (r.data?.records || [])
  zones.push(...rows.map(z => ({ label: z.name, value: z.id })))
})

const dlg = reactive({ visible: false, row: null, reason: '' })
function openGov(r) { dlg.row = { ...r }; dlg.reason = ''; dlg.visible = true }
async function act(action) {
  const res = await post(`/admin/gd/forumPost/${dlg.row.id}/moderate`, { action, reason: dlg.reason })
  ElMessage.success(res.msg || '已生效')
  dlg.row = { ...dlg.row, ...(res.data || {}) }
  crud.value?.load?.()
}

const config = {
  title: '帖子治理', api: '/admin/gd/forumPost', perm: 'gd:forumPost', nameField: 'title', noAdd: true, noEdit: true,
  help: '全站帖子统一治理台：支持全站置顶、专区置顶、沉底（新回复不再顶起）、加精（自动发 20 不可提现掼豆且防重）、锁评、平台屏蔽与恢复，所有动作自动记入只读「版主审计日志」。',
  search: [
    { prop: 'zoneId', label: '专区', type: 'select', options: () => zones },
    { prop: 'title', label: '标题' },
    { prop: 'pinLevel', label: '置顶', type: 'dict', dict: 'gd_forum_pin_level' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'gd_forum_post_status' }
  ],
  columns: [
    { prop: 'id', label: 'ID', minWidth: 56 },
    { prop: 'zoneName', label: '专区', sortable: false, minWidth: 118 },
    { prop: 'title', label: '标题', link: true, minWidth: 220, showOverflowTooltip: true },
    { prop: 'authorName', label: '作者', sortable: false, minWidth: 96 },
    { prop: 'pinLevel', label: '置顶', dict: 'gd_forum_pin_level', minWidth: 86 },
    { prop: 'isEssence', label: '精华', minWidth: 58, formatter: r => r.isEssence ? '精' : '-' },
    { prop: 'isSunk', label: '沉底', minWidth: 58, formatter: r => r.isSunk ? '沉' : '-' },
    { prop: 'viewCount', label: '阅', minWidth: 54 },
    { prop: 'commentCount', label: '评', minWidth: 54 },
    { prop: 'likeCount', label: '赞', minWidth: 54 },
    { prop: 'status', label: '状态', dict: 'gd_forum_post_status', minWidth: 84 },
    { prop: 'createTime', label: '发帖时间', minWidth: 150 }
  ],
  actions: [
    { label: '治理 / 预览', click: openGov }
  ]
}
</script>

<style scoped>
.meta { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; font-size: 12.5px; color: var(--gd-text-2); margin-bottom: 10px; }
.body { background: var(--el-fill-color-light); padding: 12px 14px; border-radius: 10px; max-height: 44vh; overflow: auto; white-space: pre-wrap; line-height: 1.7; font-size: 13.5px; }
.ops { display: flex; flex-wrap: wrap; gap: 8px; }
</style>
