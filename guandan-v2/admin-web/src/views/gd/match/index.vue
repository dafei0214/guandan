<template>
  <CrudPage ref="crud" :config="config">
    <template #detail="{ row }">
      <div v-if="row?.playerDetails" class="players">
        <div class="pt">参与者与订阅消息授权（{{ row.playerDetails.length }}/{{ row.maxPlayers }}）
          <span v-if="row.booking" class="lock">已锁桌：{{ row.booking.tableName }} · {{ row.booking.bookDate }} {{ row.booking.slot }}（<DictTag type="gd_booking_status" :value="row.booking.status" />）</span>
        </div>
        <el-table :data="row.playerDetails" border size="small" max-height="260">
          <el-table-column type="index" label="#" width="44" align="center" />
          <el-table-column label="会员" min-width="120"><template #default="{ row: p }">{{ p.nickname }}<el-tag v-if="p.isCreator" size="small" type="danger" style="margin-left:6px">发起人</el-tag></template></el-table-column>
          <el-table-column prop="phone" label="手机号" min-width="120" />
          <el-table-column label="段位" min-width="80"><template #default="{ row: p }"><DictTag type="gd_rank_level" :value="p.rankLevel" /></template></el-table-column>
          <el-table-column prop="joinTime" label="加入时间" min-width="150" />
          <el-table-column label="信用分" min-width="70" align="center"><template #default="{ row: p }"><span :style="p.creditScore < 80 ? 'color:#ff3b30' : ''">{{ p.creditScore }}</span></template></el-table-column>
          <el-table-column label="到场" min-width="80" align="center"><template #default="{ row: p }"><DictTag type="gd_attend_status" :value="p.attend" /></template></el-table-column>
          <el-table-column label="战绩" min-width="90" align="center"><template #default="{ row: p }"><DictTag type="gd_match_result" :value="p.result" /><span v-if="p.resultPoints" class="rp">+{{ p.resultPoints }}</span></template></el-table-column>
          <el-table-column label="订阅授权" min-width="90" align="center"><template #default="{ row: p }"><el-tag size="small" :type="p.subscribe ? 'success' : 'info'">{{ p.subscribe ? '已授权' : '未授权' }}</el-tag></template></el-table-column>
          <el-table-column label="满员通知" min-width="150"><template #default="{ row: p }">
            <template v-if="p.noticeTime"><DictTag type="gd_wx_status" :value="p.wxStatus" /> <span class="t2">{{ String(p.noticeTime).slice(5, 16) }}</span></template>
            <span v-else class="t2">未满员</span>
          </template></el-table-column>
        </el-table>
      </div>
    </template>
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import DictTag from '@/components/DictTag.vue'

const crud = ref()

const config = {
  title: '约局', api: '/admin/gd/match', perm: 'gd:match', importable: false, nameField: 'title',
  help: '用户在H5“约搭子”大厅发起约局。人满后系统自动发送站内消息，并向已授权订阅消息的参与者推送微信订阅消息（详情可查看每人的授权与推送状态）。平台也可在此发布官方约局。',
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
    { prop: 'fullNotified', label: '已发满员通知', dict: 'sys_yes_no' }, { prop: 'description', label: '说明', long: true }
  ],
  defaults: { maxPlayers: 4, duration: 3 },
  actions: [
    { label: '取消约局', perm: 'gd:match:edit', type: 'danger', show: r => r.status <= 1, click: async (r, c) => {
      const { value } = await ElMessageBox.prompt('请填写取消原因（将通知全部参与者）', '取消约局', { inputValue: '基地临时安排调整', closeOnClickModal: false })
      const res = await c.put('/admin/gd/match/cancel/' + r.id + '?reason=' + encodeURIComponent(value || '')); ElMessage.success(res.msg); c.load() } }
  ]
}
</script>

<style scoped>
.rp { margin-left: 4px; color: #34c759; font-size: 12px; }
.players { margin-top: 14px; }
.pt { font-weight: 600; margin-bottom: 8px; display: flex; justify-content: space-between; align-items: center; }
.lock { font-weight: 400; font-size: 13px; color: #34c759; }
.t2 { color: var(--gd-text-2); font-size: 12px; }
</style>
