<template>
  <CrudPage ref="crud" :config="config">
    <template #detail="{ row }">
      <div v-if="row" class="mb">
        <div class="mt">参团成员</div>
        <el-table :data="row.members || []" size="small" border>
          <el-table-column type="index" label="#" width="50" />
          <el-table-column prop="nickname" label="会员" min-width="120"><template #default="{ row: m }">{{ m.nickname }}<el-tag v-if="m.leader" size="small" type="warning" style="margin-left:6px">团长</el-tag></template></el-table-column>
          <el-table-column prop="orderNo" label="订单号" min-width="190" />
          <el-table-column label="支付状态" min-width="90"><template #default="{ row: m }"><DictTag type="gd_pay_status" :value="m.payStatus" /></template></el-table-column>
          <el-table-column prop="payTime" label="支付时间" min-width="160" />
        </el-table>
      </div>
    </template>
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import CrudPage from '@/components/CrudPage.vue'
import DictTag from '@/components/DictTag.vue'

const crud = ref()
const config = {
  title: '拼团记录', api: '/admin/gd/groupTeam', perm: 'gd:groupTeam', noAdd: true, noEdit: true, noDelete: true,
  help: '会员在 H5“活动专区”发起或参加拼团。团长支付后开团，凑满人数自动成团并给每位成员发卡；超过时限未成团由“卡券过期处理”任务自动退款（模拟支付原路退回）并通知。',
  search: [{ prop: 'teamNo', label: '团号' }, { prop: 'activityId', label: '活动ID', type: 'number' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_group_status' }, { prop: 'createTime', label: '开团时间', type: 'daterange' }],
  columns: [
    { prop: 'teamNo', label: '团号', link: true, minWidth: 170 }, { prop: 'activityName', label: '活动', sortable: false, minWidth: 180 },
    { prop: 'leaderName', label: '团长', sortable: false }, { prop: 'joinedCount', label: '已支付/成团', minWidth: 110, formatter: r => `${r.joinedCount}/${r.groupSize}` },
    { prop: 'status', label: '状态', dict: 'gd_group_status', minWidth: 90 }, { prop: 'expireTime', label: '截止时间', minWidth: 160 },
    { prop: 'successTime', label: '成团时间', minWidth: 160 }, { prop: 'createTime', label: '开团时间', minWidth: 160 }
  ],
  detail: [
    { prop: 'teamNo', label: '团号' }, { prop: 'activityName', label: '活动' }, { prop: 'leaderName', label: '团长' },
    { prop: 'status', label: '状态', dict: 'gd_group_status' }, { prop: 'groupSize', label: '成团人数' }, { prop: 'joinedCount', label: '已支付人数' },
    { prop: 'expireTime', label: '截止时间' }, { prop: 'successTime', label: '成团时间' }, { prop: 'createTime', label: '开团时间' }
  ]
}
</script>
<style scoped>
.mb { margin-top: 14px; } .mt { font-weight: 600; margin-bottom: 8px; }
</style>
