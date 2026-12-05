<template>
  <CrudPage :config="config" />
</template>

<script setup>
import CrudPage from '@/components/CrudPage.vue'

const config = {
  title: '商品分类', api: '/admin/gd/shopCategory', perm: 'gd:shopCategory', nameField: 'name',
  help: '供应商城的商品分类，H5 商城首页按排序展示启用的分类。分类下有商品时不能删除，可改为停用。',
  search: [{ prop: 'name', label: '分类名称' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }],
  columns: [
    { prop: 'id', label: 'ID', minWidth: 60 }, { prop: 'icon', label: '图标', type: 'image', minWidth: 70 }, { prop: 'name', label: '分类名称', link: true, minWidth: 140 },
    { prop: 'description', label: '说明', minWidth: 200 }, { prop: 'goodsCount', label: '商品数', sortable: false, minWidth: 80 }, { prop: 'sort', label: '排序', minWidth: 70 },
    { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 80 }
  ],
  form: [
    { prop: 'name', label: '分类名称', required: true, maxlength: 30 }, { prop: 'sort', label: '排序', type: 'number' },
    { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' }, { prop: 'description', label: '说明', maxlength: 100 }, { prop: 'icon', label: '图标', type: 'image' }
  ],
  defaults: { sort: 0, status: 0 }
}
</script>
