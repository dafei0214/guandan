<template>
  <CrudPage ref="crud" :config="config">
    <template #detail="{ row }">
      <div v-if="row" class="mb">
        <div class="mt">每局记录</div>
        <el-table v-loading="loading" :data="rounds" size="small" border>
          <el-table-column prop="roundNo" label="局" width="56" />
          <el-table-column label="打几" width="70"><template #default="{ row: r }">{{ L(r.playLevel) }}</template></el-table-column>
          <el-table-column label="头游方" min-width="110"><template #default="{ row: r }">{{ r.winSide === 'A' ? row.teamA : row.teamB }}</template></el-table-column>
          <el-table-column label="结果" min-width="100"><template #default="{ row: r }"><DictTag type="gd_score_result" :value="r.result" /></template></el-table-column>
          <el-table-column label="局后级数" min-width="100"><template #default="{ row: r }">{{ L(r.levelA) }} : {{ L(r.levelB) }}</template></el-table-column>
          <el-table-column prop="note" label="说明" min-width="180" />
        </el-table>
      </div>
    </template>
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import CrudPage from '@/components/CrudPage.vue'
import DictTag from '@/components/DictTag.vue'
import { get } from '@/api/request'

const crud = ref(), rounds = ref([]), loading = ref(false)
const L = l => ({ 11: 'J', 12: 'Q', 13: 'K', 14: 'A' }[l] || l)
const config = {
  title: '日常记分', api: '/admin/gd/scoreGame', perm: 'gd:scoreGame', noAdd: true, noEdit: true,
  help: '会员在 H5“记分本”中记录线下牌局：每局选择头游方与结果（双下升 3 级、对家三游升 2 级、对家末游升 1 级），系统自动计算打几、判断过 A。打 A 未过次数上限见“参数配置 → 记分”。\n只记级数，不记录任何金额。',
  onDetail: async (r) => { loading.value = true; rounds.value = []; try { rounds.value = (await get('/admin/gd/scoreGame/rounds/' + r.id)).data } finally { loading.value = false } },
  search: [{ prop: 'title', label: '标题' }, { prop: 'memberId', label: '创建人', type: 'member' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_score_status' }, { prop: 'createTime', label: '创建时间', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'title', label: '标题', link: true, minWidth: 180 }, { prop: 'memberName', label: '创建人', sortable: false },
    { prop: 'levelA', label: '比分', minWidth: 160, formatter: r => `${r.teamA} ${L(r.levelA)} : ${L(r.levelB)} ${r.teamB}` }, { prop: 'roundCount', label: '局数', minWidth: 70 },
    { prop: 'winner', label: '过A方', minWidth: 90, formatter: r => (r.winner ? (r.winner === 'A' ? r.teamA : r.teamB) : '-') },
    { prop: 'status', label: '状态', dict: 'gd_score_status', minWidth: 80 }, { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  detail: [
    { prop: 'title', label: '标题' }, { prop: 'memberName', label: '创建人' }, { prop: 'teamA', label: 'A队' }, { prop: 'teamB', label: 'B队' },
    { prop: 'roundCount', label: '局数' }, { prop: 'status', label: '状态', dict: 'gd_score_status' }, { prop: 'createTime', label: '创建时间' }
  ]
}
</script>
<style scoped>
.mb { margin-top: 14px; } .mt { font-weight: 600; margin-bottom: 8px; }
</style>
