<template>
  <CrudPage ref="crud" :config="config">
    <template #summary>
      <div class="rules"><span>会员在 H5 个人主页互相关注即成为牌友，可一键邀请约局、组队报名双人赛。后台仅支持查询与解除关注（如处理骚扰投诉）。</span></div>
    </template>
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const config = {
  title: '牌友关系', api: '/admin/gd/memberFollow', perm: 'gd:memberFollow', noAdd: true, noEdit: true,
  search: [{ prop: 'memberId', label: '会员', type: 'member' }, { prop: 'followId', label: '关注对象', type: 'member' }, { prop: 'createTime', label: '关注时间', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'memberName', label: '会员', sortable: false }, { prop: 'memberId', label: '会员ID' },
    { prop: 'followName', label: '关注对象', sortable: false }, { prop: 'followId', label: '关注对象ID' },
    { prop: 'mutualText', label: '互相关注', sortable: false, minWidth: 90 }, { prop: 'createTime', label: '关注时间', minWidth: 160 }
  ]
}
</script>

<style scoped>
.rules { font-size: 12px; color: var(--gd-text-2); background: var(--el-fill-color-light); border-radius: 8px; padding: 6px 12px; margin-bottom: 10px; }
</style>
