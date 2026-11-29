<template>
  <ProCrudPage
    title="邀请裂变数据"
    api-url="/biz/invites"
    export-url="/biz/invites/export"
    export-name="用户邀请裂变数据报表"
    search-placeholder="邀请人 / 被邀请好友 / 邀请码"
    help-text="实时追踪用户通过移动端专属海报/邀请码裂变拉新数据，记录双方自动获得的基地免费体验券编码，支持报表导出。"
    :can-add="false"
    :can-edit="false"
    :perms="{ delete: 'marketing:invite:delete', export: 'marketing:invite:export' }"
    :filters="[{
      prop: 'rewardStatus', label: '发券状态', type: 'select',
      options: [{ label: '双方已获券', value: 1 }, { label: '待发放', value: 0 }]
    }]"
    :columns="columns"
  />
</template>

<script setup lang="ts">
import ProCrudPage, { ColumnDef } from '@/components/ProCrudPage.vue'

const columns: ColumnDef[] = [
  { prop: 'inviterName', label: '邀请人', minWidth: 115, clickable: true },
  { prop: 'inviteeName', label: '受邀注册好友', minWidth: 120, clickable: true },
  { prop: 'inviteCode', label: '专属邀请码', width: 118, align: 'center' },
  { prop: 'inviterCouponCode', label: '邀请人获赠券码', minWidth: 145 },
  { prop: 'inviteeCouponCode', label: '好友获赠券码', minWidth: 145 },
  {
    prop: 'rewardStatus', label: '双边发券', width: 105, sortable: true, align: 'center',
    tagMap: { 1: { label: '双方已发券', type: 'success' }, 0: { label: '待发放', type: 'warning' } }
  },
  { prop: 'createTime', label: '邀请成功时间', width: 152, sortable: true }
]
</script>
