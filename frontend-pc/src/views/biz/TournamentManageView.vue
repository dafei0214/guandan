<template>
  <ProCrudPage
    title="官方赛事"
    api-url="/biz/tournaments"
    detail-url="/biz/tournaments/:id"
    export-url="/biz/tournaments/export"
    export-name="官方竞技赛事台账"
    search-placeholder="赛事名称 / 赛季 / 承办基地"
    help-text="发布与管理纯绿色竞技赛事赛程。点击名称或ID可在详情页查看参赛报名选手及本场积分榜。"
    :perms="{ add: 'event:add', edit: 'event:edit', delete: 'event:delete', export: 'event:export' }"
    :filters="[{
      prop: 'status', label: '赛事状态', type: 'select',
      options: [{ label: '筹备中', value: 0 }, { label: '报名中', value: 1 }, { label: '进行中', value: 2 }, { label: '已结束', value: 3 }]
    }]"
    :columns="columns"
    :form-fields="formFields"
  >
    <template #detail-extra="{ row }">
      <div v-if="row?.signups?.length" style="margin-top: 12px">
        <div style="font-weight: 600; font-size: 13px; margin-bottom: 6px">参赛选手与赛事积分榜</div>
        <el-table :data="row.signups" border size="small">
          <el-table-column prop="rankNo" label="名次" width="66" align="center" />
          <el-table-column prop="userNickname" label="选手昵称" />
          <el-table-column prop="userDanName" label="参赛段位" width="110" />
          <el-table-column prop="earnedPoints" label="本场积分" width="100" align="center" />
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
  { prop: 'title', label: '赛事名称', minWidth: 195, clickable: true },
  { prop: 'seasonName', label: '所属赛季', minWidth: 120 },
  { prop: 'baseName', label: '承办基地', minWidth: 155 },
  { prop: 'startTime', label: '开赛时间', width: 148, sortable: true },
  { prop: 'currentParticipants', label: '报名进度', width: 92, sortable: true, align: 'center', formatter: (r) => `${r.currentParticipants}/${r.maxParticipants}` },
  { prop: 'rewardPoints', label: '奖励积分', width: 88, sortable: true, align: 'center' },
  {
    prop: 'status', label: '状态', width: 82, sortable: true, align: 'center',
    tagMap: { 0: { label: '筹备中', type: 'info' }, 1: { label: '报名中', type: 'primary' }, 2: { label: '进行中', type: 'warning' }, 3: { label: '已结束', type: 'success' } }
  },
  { prop: 'createTime', label: '提交时间', width: 148, sortable: true }
]

const formFields = ref<FormFieldDef[]>([
  { prop: 'title', label: '赛事名称', required: true, full: true },
  { prop: 'seasonName', label: '所属赛季', defaultValue: '2026冬季赛季' },
  { prop: 'baseId', label: '承办基地', type: 'select', required: true, options: [] },
  { prop: 'startTime', label: '开赛时间', type: 'datetime', required: true },
  { prop: 'endTime', label: '结束时间', type: 'datetime' },
  { prop: 'maxParticipants', label: '名额上限', type: 'number', min: 8, max: 1000, defaultValue: 64 },
  { prop: 'rewardPoints', label: '冠军积分奖励', type: 'number', min: 10, max: 2000, defaultValue: 300 },
  { prop: 'status', label: '赛事状态', type: 'select', defaultValue: 1, options: [{ label: '筹备中', value: 0 }, { label: '报名中', value: 1 }, { label: '进行中', value: 2 }, { label: '已结束', value: 3 }] },
  { prop: 'danPromotionRule', label: '段位晋升说明', defaultValue: '前16名获得官方段位晋升资格' },
  { prop: 'description', label: '绿色竞技规程', type: 'textarea', full: true }
])

onMounted(async () => {
  const res: any = await request.get('/biz/bases/options')
  const f = formFields.value.find((i) => i.prop === 'baseId')
  if (f) f.options = (res.data || []).map((b: any) => ({ label: b.baseName, value: b.id }))
})
</script>
