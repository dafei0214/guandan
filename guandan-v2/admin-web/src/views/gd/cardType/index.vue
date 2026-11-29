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
  title: '会员卡类型', api: '/admin/gd/cardType', perm: 'gd:cardType', importable: true, nameField: 'name',
  help: '会员卡按“基地”维度发放：用户开卡时选择适用基地，免费次数仅在该基地核销。\n合规：会员卡仅兑换场地次数，不可提现或兑换现金。',
  search: [{ prop: 'name', label: '卡名称' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'name', label: '卡名称', link: true }, { prop: 'price', label: '售价', type: 'money' },
    { prop: 'freeTimes', label: '免费次数' }, { prop: 'validDays', label: '有效天数' }, { prop: 'description', label: '权益说明', minWidth: 220 },
    { prop: 'sort', label: '排序', minWidth: 70 }, { prop: 'status', label: '状态', dict: 'sys_normal_disable' }, { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'name', label: '卡名称', required: true }, { prop: 'price', label: '售价(元)', type: 'number', precision: 2, required: true },
    { prop: 'freeTimes', label: '免费次数', type: 'number', min: 1, required: true }, { prop: 'validDays', label: '有效天数', type: 'number', min: 1, required: true },
    { prop: 'color', label: '卡面颜色', type: 'color' }, { prop: 'sort', label: '排序', type: 'number' },
    { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' }, { prop: 'description', label: '权益说明', type: 'textarea' }
  ],
  defaults: { status: 0, sort: 0, color: '#C9A063' }
}
</script>
