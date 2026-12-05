<template>
  <CrudPage ref="crud" :config="config" />

  <!-- 版主与专区成员管理弹窗 -->
  <el-dialog v-model="mod.visible" :title="`版主与成员管理 · ${mod.zone?.name || ''}`" width="760px" :close-on-click-modal="false" draggable>
    <el-form v-if="hasPerm('gd:forumZone:edit')" inline size="small" class="mod-bar">
      <el-form-item label="会员ID"><el-input-number v-model="mod.memberId" :min="1" :controls="false" placeholder="输入会员ID" style="width:110px" /></el-form-item>
      <el-form-item label="任命角色">
        <el-select v-model="mod.role" style="width:120px">
          <el-option :value="2" label="首席版主" />
          <el-option :value="1" label="普通版主" />
          <el-option :value="0" label="普通成员" />
        </el-select>
      </el-form-item>
      <el-form-item><el-button type="primary" @click="assignMod">委任 / 调整</el-button></el-form-item>
    </el-form>

    <el-table :data="mod.members" size="small" max-height="380">
      <el-table-column prop="memberId" label="会员ID" width="76" align="center" />
      <el-table-column prop="memberName" label="昵称" min-width="120" />
      <el-table-column label="专区角色" width="110" align="center">
        <template #default="{ row }">
          <el-tag :type="row.role === 2 ? 'danger' : row.role === 1 ? 'warning' : 'info'" size="small">
            {{ row.role === 2 ? '首席版主' : row.role === 1 ? '普通版主' : '普通成员' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="禁言状态" min-width="150">
        <template #default="{ row }">
          <el-tag v-if="isMuted(row)" type="danger" size="small" effect="plain">至 {{ String(row.muteUntil).slice(0, 16).replace('T', ' ') }}</el-tag>
          <span v-else style="color:#94a3b8;font-size:12px">正常</span>
        </template>
      </el-table-column>
      <el-table-column v-if="hasPerm('gd:forumZone:edit')" label="操作" width="210" align="center">
        <template #default="{ row }">
          <el-button v-if="row.role === 0" link type="warning" @click="quickRole(row.memberId, 1)">设为版主</el-button>
          <el-button v-else link type="info" @click="quickRole(row.memberId, 0)">撤销版主</el-button>
          <el-button v-if="!isMuted(row)" link type="danger" @click="toggleMute(row.memberId, 7)">禁言7天</el-button>
          <el-button v-else link type="success" @click="toggleMute(row.memberId, 0)">解禁</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-dialog>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { get, post } from '@/api/request'
import { hasPerm } from '@/utils/perm'

const crud = ref()
const mod = reactive({ visible: false, zone: null, members: [], memberId: null, role: 1 })
const isMuted = r => r.muteUntil && new Date(r.muteUntil).getTime() > Date.now()

async function openMods(z) {
  mod.zone = z
  mod.visible = true
  mod.members = (await get(`/admin/gd/forumZone/${z.id}/members`)).data || []
}
async function assignMod() {
  if (!mod.memberId) return ElMessage.warning('请输入会员ID')
  await post(`/admin/gd/forumZone/${mod.zone.id}/moderator`, { memberId: mod.memberId, role: mod.role })
  ElMessage.success('专区角色已更新')
  mod.memberId = null
  openMods(mod.zone)
  crud.value?.load?.()
}
async function quickRole(memberId, role) {
  await post(`/admin/gd/forumZone/${mod.zone.id}/moderator`, { memberId, role })
  ElMessage.success('已更新')
  openMods(mod.zone)
}
async function toggleMute(memberId, days) {
  await post(`/admin/gd/forumZone/${mod.zone.id}/mute`, { memberId, days, reason: days > 0 ? '管理员后台禁言' : '管理员解禁' })
  ElMessage.success(days > 0 ? `已禁言 ${days} 天` : '已解除禁言')
  openMods(mod.zone)
}

const config = {
  title: '论坛专区', api: '/admin/gd/forumZone', perm: 'gd:forumZone', nameField: 'name', formWidth: '760px',
  help: '配置掼蛋论坛主题专区与加入/发帖门槛；点击行内「版主管理」可委任首席版主（大版主）与普通版主，版主在 H5 帖子详情页即可执行置顶、沉底、加精(+20掼豆)、锁评、删帖与禁言。',
  search: [{ prop: 'name', label: '专区名称' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }],
  columns: [
    { prop: 'id', label: 'ID', minWidth: 58 },
    { prop: 'name', label: '专区名称', link: true, minWidth: 150 },
    { prop: 'slug', label: '标识', minWidth: 100 },
    { prop: 'needJoinPost', label: '加入后发帖', minWidth: 96, formatter: r => r.needJoinPost ? '必须加入' : '免加入' },
    { prop: 'postMode', label: '发帖权限', minWidth: 92, formatter: r => r.postMode ? '仅版主' : '全员可发' },
    { prop: 'memberCount', label: '成员数', minWidth: 74 },
    { prop: 'postCount', label: '帖子数', minWidth: 74 },
    { prop: 'sort', label: '排序', minWidth: 66 },
    { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 76 }
  ],
  form: [
    { prop: 'name', label: '专区名称', required: true, maxlength: 60 },
    { prop: 'slug', label: '唯一标识', required: true, maxlength: 40, placeholder: '英文如 teahouse' },
    { prop: 'icon', label: 'Vant图标', maxlength: 50, placeholder: '如 chat-o / diamond-o' },
    { prop: 'sort', label: '排序', type: 'number', min: 0 },
    { prop: 'needJoinPost', label: '先加入后发帖', type: 'radio', options: [{ label: '是', value: 1 }, { label: '否', value: 0 }] },
    { prop: 'postMode', label: '发帖权限', type: 'radio', options: [{ label: '全员可发', value: 0 }, { label: '仅版主/官方', value: 1 }] },
    { prop: 'intro', label: '专区简介', type: 'textarea', rows: 2, span: 24, maxlength: 300 },
    { prop: 'notice', label: '专区公告', type: 'textarea', rows: 3, span: 24, maxlength: 500 },
    { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' }
  ],
  defaults: { icon: 'chat-o', joinMode: 0, needJoinPost: 1, postMode: 0, sort: 10, status: 0 },
  actions: [
    { label: '版主管理', click: openMods }
  ]
}
</script>

<style scoped>
.mod-bar { background: var(--el-fill-color-light); padding: 10px 10px 0; border-radius: 8px; margin-bottom: 10px; }
</style>
