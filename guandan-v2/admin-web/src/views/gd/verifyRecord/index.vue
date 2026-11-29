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
  title: '核销记录', api: '/admin/gd/verifyRecord', perm: 'gd:verifyRecord', noAdd: true, noEdit: true,
  help: '记录基地老板扫码核销、后台扣次的每一次扣减，可按基地、会员、方式筛选并导出对账。',
  search: [
    { prop: 'memberId', label: '会员', type: 'member' }, { prop: 'baseId', label: '基地', type: 'base' },
    { prop: 'verifyType', label: '核销类型', type: 'dict', dict: 'gd_verify_type' }, { prop: 'verifyWay', label: '核销方式', type: 'dict', dict: 'gd_verify_way' },
    { prop: 'operatorName', label: '操作人' }, { prop: 'createTime', label: '核销时间', type: 'daterange' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'memberName', label: '会员', sortable: false }, { prop: 'itemName', label: '卡/券', sortable: false, minWidth: 200 },
    { prop: 'baseName', label: '基地', sortable: false, minWidth: 150 }, { prop: 'verifyType', label: '核销类型', dict: 'gd_verify_type' },
    { prop: 'verifyWay', label: '核销方式', dict: 'gd_verify_way' }, { prop: 'times', label: '扣减次数', minWidth: 90 },
    { prop: 'operatorName', label: '操作人', minWidth: 160 }, { prop: 'createTime', label: '核销时间', minWidth: 160 }
  ],
  detail: [
    { prop: 'id', label: 'ID' }, { prop: 'memberName', label: '会员' }, { prop: 'itemName', label: '卡/券' }, { prop: 'baseName', label: '基地' },
    { prop: 'verifyType', label: '核销类型', dict: 'gd_verify_type' }, { prop: 'verifyWay', label: '核销方式', dict: 'gd_verify_way' },
    { prop: 'times', label: '扣减次数' }, { prop: 'operatorName', label: '操作人' }, { prop: 'createTime', label: '核销时间' }, { prop: 'remark', label: '备注' }
  ]
}
</script>
