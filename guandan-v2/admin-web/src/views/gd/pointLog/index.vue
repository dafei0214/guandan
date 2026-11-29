<template>
  <CrudPage ref="crud" :config="config">
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()

const config = {
  title: '积分流水', api: '/admin/gd/pointLog', perm: 'gd:pointLog', noAdd: true, noEdit: true, noDelete: true,
  help: '积分仅用于竞技排名与段位评定，不可兑换现金。',
  search: [{ prop: 'memberId', label: '会员', type: 'member' }, { prop: 'sourceType', label: '来源', type: 'dict', dict: 'gd_point_source' }, { prop: 'remark', label: '说明' }, { prop: 'createTime', label: '时间', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'memberName', label: '会员', sortable: false }, { prop: 'changePoints', label: '变动积分', formatter: r => (r.changePoints > 0 ? '+' : '') + r.changePoints },
    { prop: 'afterPoints', label: '变动后积分' }, { prop: 'sourceType', label: '来源', dict: 'gd_point_source' }, { prop: 'remark', label: '说明', minWidth: 220 },
    { prop: 'createBy', label: '操作人' }, { prop: 'createTime', label: '时间', minWidth: 160 }
  ]
}
</script>
