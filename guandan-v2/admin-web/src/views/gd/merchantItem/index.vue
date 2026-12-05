<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const config = {
  title: '商家商品套餐',
  api: '/admin/gd/merchantItem',
  perm: 'gd:merchantItem',
  nameField: 'name',
  help: '合作基地引流商品管理（茗茶饮品、简餐小食、包间场地套餐、官方大赛专用牌等）。展示在 H5 基地详情页，支持基地馆长仅管理本基地商品。',
  search: [
    { prop: 'name', label: '商品名称' },
    { prop: 'baseId', label: '所属基地', type: 'base' },
    { prop: 'category', label: '分类', type: 'dict', dict: 'gd_item_category' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 },
    { prop: 'cover', label: '封面', type: 'image', minWidth: 70 },
    { prop: 'name', label: '商品/套餐名称', link: true, minWidth: 195 },
    { prop: 'baseName', label: '所属基地', sortable: false, minWidth: 155 },
    { prop: 'category', label: '分类', dict: 'gd_item_category', minWidth: 92 },
    { prop: 'originPrice', label: '原价', type: 'money', minWidth: 80 },
    { prop: 'salePrice', label: '售价', type: 'money', minWidth: 84 },
    { prop: 'stock', label: '库存', minWidth: 70, align: 'center' },
    { prop: 'soldCount', label: '已售', minWidth: 70, align: 'center' },
    { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 76 },
    { prop: 'createTime', label: '创建时间', minWidth: 155 }
  ],
  form: [
    { prop: 'name', label: '商品/套餐名', required: true, span: 24 },
    { prop: 'baseId', label: '所属基地', type: 'base', required: true },
    { prop: 'category', label: '商品分类', type: 'dict', dict: 'gd_item_category', required: true },
    { prop: 'originPrice', label: '门市原价(元)', type: 'number', min: 0, precision: 2 },
    { prop: 'salePrice', label: '优惠售价(元)', type: 'number', min: 0.01, precision: 2, required: true },
    { prop: 'stock', label: '库存份数', type: 'number', min: 0, required: true },
    { prop: 'validDays', label: '核销有效天数', type: 'number', min: 1, max: 365 },
    { prop: 'sort', label: '排序', type: 'number' },
    { prop: 'status', label: '上下架状态', type: 'radio', dict: 'sys_normal_disable' },
    { prop: 'cover', label: '商品封面', type: 'image' },
    { prop: 'intro', label: '套餐内容说明', type: 'textarea' }
  ],
  defaults: { category: 1, stock: 100, validDays: 30, sort: 0, status: 0 }
}
</script>
