<template>
  <div class="single-screen-page">
    <ProCrudPage
      ref="crudRef"
      title="积分与段位"
      api-url="/biz/scores"
      template-url="/biz/scores/template"
      import-url="/biz/scores/import"
      export-url="/biz/scores/export"
      export-name="选手竞技积分与段位流水"
      search-placeholder="选手昵称 / 赛事名称 / 评定说明"
      help-text="支持手工录入比赛积分并自动/指定调整段位，同时支持下载模板Excel批量导入整场赛事成绩。点击「实时段位/积分榜」可预览H5排行榜实时排名。"
      add-text="录入积分/调段"
      :can-edit="false"
      :perms="{ add: 'rank:add', delete: 'rank:delete', import: 'rank:import', export: 'rank:export' }"
      :filters="[{
        prop: 'afterDan', label: '评定段位', type: 'select',
        options: danNames.map((n) => ({ label: n, value: n }))
      }]"
      :columns="columns"
      :form-fields="formFields"
    >
      <template #toolbar-extra>
        <el-button type="warning" plain @click="openRankBoard">
          <el-icon><Trophy /></el-icon>实时排行榜预览
        </el-button>
      </template>
    </ProCrudPage>

    <!-- 段位与积分双榜预览弹窗 -->
    <el-dialog v-model="rankVisible" title="全平台竞技排行榜实时预览（段位榜 / 积分榜）" width="840px" :close-on-click-modal="false" class="wide-dialog">
      <div style="margin-bottom: 10px">
        <el-segmented v-model="rankType" :options="[{ label: '段位排行榜', value: 'dan' }, { label: '积分排行榜', value: 'points' }]" @change="loadRankBoard" />
      </div>
      <el-table :data="rankRows" border stripe height="380px">
        <el-table-column type="index" label="排名" width="66" align="center" />
        <el-table-column prop="nickname" label="选手昵称" min-width="130" />
        <el-table-column prop="username" label="账号" min-width="115" />
        <el-table-column prop="danName" label="竞技段位" width="115" align="center">
          <template #default="{ row }"><el-tag size="small" type="warning">{{ row.danName }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="totalPoints" label="累计竞技积分" width="120" align="center">
          <template #default="{ row }"><b>{{ row.totalPoints }} 分</b></template>
        </el-table-column>
        <el-table-column prop="memberCardType" label="会员等级" width="110" align="center" />
      </el-table>
      <template #footer><el-button type="primary" @click="rankVisible = false">关闭</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import request from '@/utils/request'
import ProCrudPage, { ColumnDef, FormFieldDef } from '@/components/ProCrudPage.vue'

const crudRef = ref()
const rankVisible = ref(false)
const rankType = ref<'dan' | 'points'>('dan')
const rankRows = ref<any[]>([])

const danNames = ['业余一段', '业余二段', '业余三段', '业余四段', '竞技五段', '竞技六段', '竞技七段', '竞技八段', '竞技九段', '特级大师']

const columns: ColumnDef[] = [
  { prop: 'userNickname', label: '选手昵称', minWidth: 120, clickable: true },
  { prop: 'tournamentTitle', label: '关联赛事 / 来源', minWidth: 195, clickable: true },
  { prop: 'changePoints', label: '本次积分', width: 92, sortable: true, align: 'center', formatter: (r) => (r.changePoints >= 0 ? `+${r.changePoints}` : `${r.changePoints}`) },
  { prop: 'afterPoints', label: '总积分', width: 90, sortable: true, align: 'center' },
  { prop: 'beforeDan', label: '原段位', width: 96, align: 'center' },
  { prop: 'afterDan', label: '现评定段位', width: 102, align: 'center' },
  { prop: 'reason', label: '评定说明', minWidth: 165 },
  { prop: 'operatorName', label: '录入人', width: 90 },
  { prop: 'createTime', label: '提交时间', width: 148, sortable: true }
]

const formFields = ref<FormFieldDef[]>([
  { prop: 'userId', label: '选择选手', type: 'select', required: true, options: [] },
  { prop: 'tournamentTitle', label: '赛事/来源名称', required: true, defaultValue: '2026华东城市掼蛋竞技公开赛' },
  { prop: 'changePoints', label: '增减竞技积分', type: 'number', min: -1000, max: 3000, defaultValue: 120, required: true },
  {
    prop: 'targetDanLevel', label: '指定评定段位', type: 'select',
    options: danNames.map((n, i) => ({ label: `${n} (${i + 1}段)`, value: i + 1 }))
  },
  { prop: 'reason', label: '评定说明', type: 'textarea', full: true, defaultValue: '官方赛程成绩录入与段位晋升' }
])

async function openRankBoard() {
  rankVisible.value = true
  await loadRankBoard()
}

async function loadRankBoard() {
  const res: any = await request.get('/h5/rankings', { params: { pageNum: 1, pageSize: 30, type: rankType.value } })
  rankRows.value = res.data?.records || []
}

onMounted(async () => {
  const res: any = await request.get('/sys/users', { params: { pageNum: 1, pageSize: 60 } })
  const f = formFields.value.find((i) => i.prop === 'userId')
  if (f) f.options = (res.data?.records || []).map((u: any) => ({ label: `${u.nickname} (${u.username} · ${u.danName})`, value: u.id }))
})
</script>
