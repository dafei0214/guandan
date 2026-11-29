<template>
  <ProCrudPage
    title="约搭子大厅"
    api-url="/biz/matches"
    detail-url="/biz/matches/:id"
    export-url="/biz/matches/export"
    export-name="约搭子约局记录"
    search-placeholder="约局主题 / 合作基地 / 发起人"
    help-text="监管用户发起的线下绿色切磋约局。点击ID或主题可在详情弹窗查看完整报名牌友名单与满员微信订阅消息推送回执。"
    :perms="{ add: 'match:add', edit: 'match:edit', delete: 'match:delete', export: 'match:export' }"
    :filters="[
      { prop: 'status', label: '约局状态', type: 'select', options: [{ label: '招募中', value: 0 }, { label: '已满员', value: 1 }, { label: '已结束', value: 2 }, { label: '已取消', value: 3 }] },
      { prop: 'dateScope', label: '开局时间', type: 'select', options: [{ label: '今天', value: 'today' }, { label: '明天', value: 'tomorrow' }] }
    ]"
    :columns="columns"
    :form-fields="formFields"
  >
    <template #detail-extra="{ row }">
      <div v-if="row?.participants?.length" style="margin-top: 12px">
        <div style="font-weight: 600; font-size: 13px; margin-bottom: 6px">已报名牌友名单 & 满员订阅消息状态</div>
        <el-table :data="row.participants" border size="small">
          <el-table-column prop="userNickname" label="选手昵称" />
          <el-table-column prop="userDanName" label="竞技段位" width="110" />
          <el-table-column label="微信订阅通知" width="140" align="center">
            <template #default="{ row: p }">
              <el-tag size="small" :type="p.notifiedFlag === 1 ? 'success' : 'info'">
                {{ p.notifiedFlag === 1 ? '已推送满员通知' : '已订阅待满员' }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </template>
  </ProCrudPage>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import request from '@/utils/request'
import ProCrudPage, { ColumnDef, FormFieldDef } from '@/components/ProCrudPage.vue'

const columns: ColumnDef[] = [
  { prop: 'title', label: '约局主题', minWidth: 185, sortable: true, clickable: true },
  { prop: 'baseName', label: '合作基地', minWidth: 160 },
  { prop: 'creatorName', label: '发起人', width: 100 },
  { prop: 'matchTime', label: '开局时间', width: 148, sortable: true },
  { prop: 'currentPlayers', label: '报名进度', width: 92, sortable: true, align: 'center', formatter: (r) => `${r.currentPlayers}/${r.maxPlayers} 人` },
  {
    prop: 'status', label: '状态', width: 84, sortable: true, align: 'center',
    tagMap: { 0: { label: '招募中', type: 'primary' }, 1: { label: '已满员', type: 'success' }, 2: { label: '已结束', type: 'info' }, 3: { label: '已取消', type: 'danger' } }
  },
  {
    prop: 'notifySent', label: '满员通知', width: 92, align: 'center',
    tagMap: { 1: { label: '已推送', type: 'success' }, 0: { label: '待满员', type: 'info' } }
  },
  { prop: 'createTime', label: '提交时间', width: 148, sortable: true }
]

const formFields = ref<FormFieldDef[]>([
  { prop: 'title', label: '约局主题', required: true, full: true },
  { prop: 'baseId', label: '合作基地', type: 'select', required: true, options: [] },
  { prop: 'matchTime', label: '开局时间', type: 'datetime', required: true },
  { prop: 'maxPlayers', label: '目标人数', type: 'number', min: 4, max: 32, step: 4, defaultValue: 4 },
  { prop: 'minDanLevel', label: '建议最低段位', type: 'number', min: 1, max: 10, defaultValue: 1 },
  { prop: 'status', label: '约局状态', type: 'select', defaultValue: 0, options: [{ label: '招募中', value: 0 }, { label: '已满员', value: 1 }, { label: '已结束', value: 2 }, { label: '已取消', value: 3 }] },
  { prop: 'remark', label: '约局说明', type: 'textarea', full: true }
])

onMounted(async () => {
  const res: any = await request.get('/biz/bases/options')
  const field = formFields.value.find((f) => f.prop === 'baseId')
  if (field) field.options = (res.data || []).map((b: any) => ({ label: b.baseName, value: b.id }))
})
</script>
