<template>
  <CrudPage ref="crud" :config="config">
    <template #dialogs="{ ctx }">
      <el-dialog v-model="autoShow" title="按赛事成绩自动颁发荣誉证书" width="460px" :close-on-click-modal="false">
        <el-form label-width="88px">
          <el-form-item label="选择赛事" required>
            <RemoteSelect v-model="autoEventId" kind="event" placeholder="选择已出成绩的赛事" />
          </el-form-item>
        </el-form>
        <p style="font-size:12px;color:var(--el-text-color-secondary);margin:0 0 8px 88px">
          自动为前 8 名颁发唯一编号电子证书（冠军/亚军/季军/优胜奖/风尚奖），同步写入选手成长档案并站内通知。
        </p>
        <template #footer>
          <el-button @click="autoShow = false">取消</el-button>
          <el-button type="primary" :loading="autoLoading" @click="runAuto(ctx)">立即自动发奖</el-button>
        </template>
      </el-dialog>
    </template>
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { post } from '@/api/request'
import CrudPage from '@/components/CrudPage.vue'
import RemoteSelect from '@/components/RemoteSelect.vue'

const crud = ref()
const autoShow = ref(false), autoEventId = ref(null), autoLoading = ref(false)
const H5 = import.meta.env.VITE_H5_BASE || location.origin.replace(':5173', ':5174') + '/h5/'

async function runAuto(ctx) {
  if (!autoEventId.value) return ElMessage.warning('请选择赛事')
  autoLoading.value = true
  try {
    const res = await post(`/admin/gd/award/auto/${autoEventId.value}`)
    ElMessage.success(res.msg || '发奖完成')
    autoShow.value = false
    ctx.load()
  } finally {
    autoLoading.value = false
  }
}

const config = {
  title: '赛事颁奖证书',
  api: '/admin/gd/award',
  perm: 'gd:award',
  nameField: 'certNo',
  help: '管理赛事获奖名单与唯一防伪电子证书编号。支持一键按赛事最终成绩自动颁奖，也可手动增补“最佳搭档”“道德风尚”等特别奖项；获奖选手可在 H5 端生成 Apple 黑金证书海报。',
  toolbar: [
    { label: '按成绩自动颁奖', type: 'warning', plain: false, icon: 'Trophy', perm: 'gd:award:add', click: () => { autoShow.value = true } }
  ],
  search: [
    { prop: 'eventId', label: '赛事', type: 'event' },
    { prop: 'memberId', label: '获奖选手', type: 'member' },
    { prop: 'certNo', label: '证书编号' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 },
    { prop: 'certNo', label: '证书编号', link: true, minWidth: 165 },
    { prop: 'eventName', label: '所属赛事', sortable: false, minWidth: 195 },
    { prop: 'memberName', label: '获奖选手', sortable: false, minWidth: 110 },
    { prop: 'awardTitle', label: '奖项名称', minWidth: 135 },
    { prop: 'ranking', label: '名次', minWidth: 68, align: 'center' },
    { prop: 'pointsAwarded', label: '奖励积分', minWidth: 88, align: 'center' },
    { prop: 'issueTime', label: '颁发时间', minWidth: 155 }
  ],
  form: [
    { prop: 'eventId', label: '所属赛事', type: 'event', required: true },
    { prop: 'memberId', label: '获奖选手', type: 'member', required: true },
    { prop: 'awardTitle', label: '奖项名称', required: true, placeholder: '如：冠军 / 最佳搭档奖' },
    { prop: 'teamName', label: '队伍名称', placeholder: '选填' },
    { prop: 'ranking', label: '名次', type: 'number', min: 1, max: 128 },
    { prop: 'pointsAwarded', label: '奖励积分', type: 'number', min: 0 },
    { prop: 'certNo', label: '证书编号', placeholder: '留空自动生成唯一编号' },
    { prop: 'remark', label: '颁奖评语', type: 'textarea' }
  ],
  defaults: { ranking: 1, pointsAwarded: 100 },
  actions: [
    {
      label: '预览证书',
      type: 'primary',
      click: r => window.open(`${H5}#/event/${r.eventId}/cert/${r.id}`, '_blank')
    }
  ]
}
</script>
