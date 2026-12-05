<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const config = {
  title: '牌桌', api: '/admin/gd/baseTable', perm: 'gd:baseTable', nameField: 'tableName',
  help: '维护基地可预约的牌桌（大厅/包间）。可预约时段在“基地信息”中设置，未设置时使用参数“默认预约时段”。基地馆长只能维护本基地牌桌。',
  search: [
    { prop: 'baseId', label: '基地', type: 'base' }, { prop: 'tableName', label: '牌桌名称' },
    { prop: 'tableType', label: '类型', type: 'dict', dict: 'gd_table_type' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'baseName', label: '基地', sortable: false, minWidth: 170 },
    { prop: 'tableName', label: '牌桌名称', link: true }, { prop: 'tableType', label: '类型', dict: 'gd_table_type', minWidth: 80 },
    { prop: 'capacity', label: '容纳人数', minWidth: 90 }, { prop: 'price', label: '台费(元/小时)', type: 'money', minWidth: 110 },
    { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 80 }, { prop: 'sort', label: '排序', minWidth: 70 },
    { prop: 'remark', label: '备注', minWidth: 160 }, { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'baseId', label: '所属基地', type: 'base', required: true, lockOnEdit: true, help: '基地馆长新增时自动为本基地' },
    { prop: 'tableName', label: '牌桌名称', required: true, placeholder: '如：A1 大厅 / V1 包间' },
    { prop: 'tableType', label: '类型', type: 'radio', dict: 'gd_table_type' }, { prop: 'capacity', label: '容纳人数', type: 'number', min: 2, max: 20 },
    { prop: 'price', label: '台费(元/小时)', type: 'number', min: 0, precision: 2, help: '基地按小时计费时，台费 = 每小时价格 × 小时数；为 0 表示免台费' },
    { prop: 'sort', label: '排序', type: 'number', min: 0 }, { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' },
    { prop: 'remark', label: '备注', type: 'textarea' }
  ],
  defaults: { tableType: 1, capacity: 4, status: 0, sort: 1 }
}
</script>
