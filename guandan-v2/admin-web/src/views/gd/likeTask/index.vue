<template>
  <CrudPage ref="crud" :config="config">
    <template #detail="{ row }">
      <div v-if="row" class="mb">
        <div class="mt">点赞好友（{{ row.likers?.length || 0 }}）</div>
        <el-table :data="row.likers || []" size="small" border>
          <el-table-column type="index" label="#" width="50" />
          <el-table-column prop="nickname" label="会员" min-width="140" />
          <el-table-column prop="time" label="点赞时间" min-width="160" />
        </el-table>
      </div>
    </template>
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const config = {
  title: '集赞记录', api: '/admin/gd/likeTask', perm: 'gd:likeTask', noAdd: true, noEdit: true, noDelete: true,
  help: '会员在“集赞解锁”类活动中发起集赞并分享，每位好友对同一集赞只能点 1 次、不能给自己点，每人每日点赞上限见“参数配置 → 集赞”。好友可以打开分享链接点赞，也可以输入助力码点赞（原“集赞领券助力码”已并入）。集满目标赞数自动发放活动配置的优惠券；活动结束未集满由“卡券过期处理”任务置为已过期。',
  search: [{ prop: 'shareCode', label: '助力码' }, { prop: 'activityId', label: '活动ID', type: 'number' }, { prop: 'memberId', label: '发起人', type: 'member' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_like_status' }, { prop: 'createTime', label: '发起时间', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'activityName', label: '活动', sortable: false, minWidth: 180 }, { prop: 'shareCode', label: '助力码', minWidth: 110 }, { prop: 'memberName', label: '发起人', sortable: false },
    { prop: 'likedCount', label: '进度', minWidth: 90, formatter: r => `${r.likedCount}/${r.target}` }, { prop: 'status', label: '状态', dict: 'gd_like_status', minWidth: 90 },
    { prop: 'expireTime', label: '截止时间', minWidth: 160 }, { prop: 'unlockTime', label: '解锁时间', minWidth: 160 }, { prop: 'createTime', label: '发起时间', minWidth: 160 }
  ],
  detail: [
    { prop: 'activityName', label: '活动' }, { prop: 'shareCode', label: '助力码' }, { prop: 'memberName', label: '发起人' }, { prop: 'target', label: '目标赞数' }, { prop: 'likedCount', label: '已获赞' },
    { prop: 'status', label: '状态', dict: 'gd_like_status' }, { prop: 'couponId', label: '获得券ID' }, { prop: 'expireTime', label: '截止时间' }, { prop: 'unlockTime', label: '解锁时间' }, { prop: 'createTime', label: '发起时间' }
  ]
}
</script>
<style scoped>
.mb { margin-top: 14px; } .mt { font-weight: 600; margin-bottom: 8px; }
</style>
