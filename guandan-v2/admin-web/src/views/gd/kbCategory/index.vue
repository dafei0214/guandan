<template>
  <CrudPage :config="config" />
</template>

<script setup>
import CrudPage from '@/components/CrudPage.vue'

const config = {
  title: '知识分类', api: '/admin/gd/kbCategory', perm: 'gd:kbCategory', nameField: 'name',
  help: '维护掼蛋权威知识库与知识宣传模块的分类树（竞赛规则 / 判罚细则 / 牌型技巧 / 积分编排 / 等级认定 / 导师标准 / 场馆生态 / 常见FAQ）。',
  search: [
    { prop: 'name', label: '分类名称' },
    { prop: 'code', label: '编码' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }
  ],
  columns: [
    { prop: 'id', label: 'ID', minWidth: 60 },
    { prop: 'name', label: '分类名称', link: true, minWidth: 140 },
    { prop: 'code', label: '编码', minWidth: 110 },
    { prop: 'icon', label: 'Vant图标', minWidth: 110 },
    { prop: 'summary', label: '简介', minWidth: 260, showOverflowTooltip: true },
    { prop: 'sort', label: '排序', minWidth: 70 },
    { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 80 }
  ],
  form: [
    { prop: 'name', label: '分类名称', required: true, maxlength: 60 },
    { prop: 'code', label: '分类编码', required: true, maxlength: 40, placeholder: '如 RULES / PENALTY' },
    { prop: 'icon', label: '图标名', maxlength: 60, placeholder: 'Vant 图标名，如 award-o' },
    { prop: 'sort', label: '排序', type: 'number', min: 0 },
    { prop: 'summary', label: '简介', type: 'textarea', rows: 2, span: 24, maxlength: 200 },
    { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' }
  ],
  defaults: { icon: 'notes-o', sort: 10, status: 0 }
}
</script>
