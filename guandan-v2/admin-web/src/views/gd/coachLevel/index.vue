<template>
  <CrudPage :config="config" />
</template>

<script setup>
import CrudPage from '@/components/CrudPage.vue'

const config = {
  title: '陪打收费标准', api: '/admin/gd/coachLevel', perm: 'gd:coachLevel', nameField: 'name',
  help: '陪打分初级、中级、高级、专业级四档，每档设置每小时价格、起订小时和单次最多小时。会员下单时按陪打师当前等级的价格计费，改价只影响之后的新预约。\n平台服务费按比例从陪打金额中计提，用于对账。',
  search: [{ prop: 'level', label: '等级', type: 'dict', dict: 'gd_coach_level' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }],
  columns: [
    { prop: 'level', label: '等级', dict: 'gd_coach_level', minWidth: 80 }, { prop: 'name', label: '名称', link: true, minWidth: 100 },
    { prop: 'priceHour', label: '每小时', minWidth: 90, formatter: r => '¥' + r.priceHour }, { prop: 'minHours', label: '起订(小时)', minWidth: 100 }, { prop: 'maxHours', label: '最多(小时)', minWidth: 100 },
    { prop: 'commissionRate', label: '服务费', minWidth: 80, formatter: r => (r.commissionRate ?? 0) + '%' }, { prop: 'coachCount', label: '陪打师', sortable: false, minWidth: 80 },
    { prop: 'requirement', label: '等级要求', minWidth: 200 }, { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 80 }
  ],
  form: [
    { prop: 'level', label: '等级', type: 'dict', dict: 'gd_coach_level', required: true }, { prop: 'name', label: '名称', required: true },
    { prop: 'priceHour', label: '每小时价格(元)', type: 'number', min: 0.01, precision: 2, required: true }, { prop: 'commissionRate', label: '平台服务费(%)', type: 'number', min: 0, max: 100, precision: 1 },
    { prop: 'minHours', label: '起订小时', type: 'number', min: 1, max: 12 }, { prop: 'maxHours', label: '单次最多小时', type: 'number', min: 1, max: 12 },
    { prop: 'sort', label: '排序', type: 'number' }, { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' },
    { prop: 'requirement', label: '等级要求', type: 'textarea', rows: 2 }, { prop: 'description', label: '服务说明', type: 'textarea', rows: 2 }
  ],
  defaults: { minHours: 2, maxHours: 6, commissionRate: 10, sort: 0, status: 0 }
}
</script>
