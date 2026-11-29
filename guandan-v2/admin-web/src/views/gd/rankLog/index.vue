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
  title: '段位记录', api: '/admin/gd/rankLog', perm: 'gd:rankLog', noAdd: true, noEdit: true, noDelete: true,
  search: [{ prop: 'memberId', label: '会员', type: 'member' }, { prop: 'afterLevel', label: '新段位', type: 'dict', dict: 'gd_rank_level' }, { prop: 'createTime', label: '时间', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'memberName', label: '会员', sortable: false }, { prop: 'beforeLevel', label: '原段位', dict: 'gd_rank_level' },
    { prop: 'afterLevel', label: '新段位', dict: 'gd_rank_level' }, { prop: 'remark', label: '说明', minWidth: 200 }, { prop: 'createBy', label: '操作人' }, { prop: 'createTime', label: '时间', minWidth: 160 }
  ]
}
</script>
