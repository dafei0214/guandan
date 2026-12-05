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
  help: '场馆卡按“基地”维度开通：已按 BP 口径支持 211 元月卡（30天不限次·自带茶）/ 985 元年卡（365天不限次·自带茶），与平台会员叠加时按最优折不重复计算。\n合规：仅限场地使用，不可提现或转赠。',
  search: [{ prop: 'name', label: '卡名称' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 64 }, { prop: 'name', label: '卡名称', link: true, minWidth: 165 }, { prop: 'price', label: '售价', type: 'money' },
    { prop: 'unlimitedFlag', label: '模式', minWidth: 96, formatter: r => r.unlimitedFlag === 1 ? '不限次·自带茶' : `${r.freeTimes} 次` },
    { prop: 'validDays', label: '有效天数', minWidth: 86 }, { prop: 'description', label: '权益说明', minWidth: 220 },
    { prop: 'sort', label: '排序', minWidth: 64 }, { prop: 'status', label: '状态', dict: 'sys_normal_disable' }, { prop: 'createTime', label: '创建时间', minWidth: 152 }
  ],
  form: [
    { prop: 'name', label: '卡名称', required: true }, { prop: 'price', label: '售价(元)', type: 'number', precision: 2, required: true },
    { prop: 'unlimitedFlag', label: '不限次(自带茶)', type: 'radio', options: [{ label: '按次卡', value: 0 }, { label: '有效期内不限次', value: 1 }] },
    { prop: 'freeTimes', label: '免费次数(不限次填9999)', type: 'number', min: 1, required: true }, { prop: 'validDays', label: '有效天数', type: 'number', min: 1, required: true },
    { prop: 'color', label: '卡面颜色', type: 'color' }, { prop: 'sort', label: '排序', type: 'number' },
    { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' }, { prop: 'description', label: '权益说明', type: 'textarea' }
  ],
  defaults: { status: 0, sort: 0, unlimitedFlag: 0, color: '#C9A063' }
}
</script>
