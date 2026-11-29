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
  title: '轮播图', api: '/admin/gd/banner', perm: 'gd:banner', nameField: 'title',
  help: '展示在H5首页顶部。跳转类型为赛事/课程/基地时，跳转目标填写对应ID；外部链接填写完整网址。建议尺寸 750×320。',
  search: [{ prop: 'title', label: '标题' }, { prop: 'linkType', label: '跳转类型', type: 'dict', dict: 'gd_link_type' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'image', label: '图片', type: 'image', minWidth: 70 }, { prop: 'title', label: '标题', link: true, minWidth: 220 },
    { prop: 'linkType', label: '跳转类型', dict: 'gd_link_type' }, { prop: 'linkValue', label: '跳转目标' }, { prop: 'sort', label: '排序', minWidth: 70 },
    { prop: 'status', label: '状态', dict: 'sys_normal_disable' }, { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'title', label: '标题', required: true, span: 24 }, { prop: 'linkType', label: '跳转类型', type: 'dict', dict: 'gd_link_type' },
    { prop: 'linkValue', label: '跳转目标', show: f => f.linkType > 0 }, { prop: 'sort', label: '排序', type: 'number' },
    { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' }, { prop: 'image', label: '图片', type: 'image', required: true }
  ],
  defaults: { linkType: 0, sort: 0, status: 0 }
}
</script>
