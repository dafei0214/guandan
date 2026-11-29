<template>
  <ProCrudPage
    title="首页轮播图"
    api-url="/biz/banners"
    search-placeholder="轮播主标题"
    help-text="配置移动端H5/小程序首页顶部的官方赛事与认证课程轮播横幅，支持排序与上下架。"
    :perms="{ add: 'marketing:banner:add', edit: 'marketing:banner:edit', delete: 'marketing:banner:delete' }"
    :filters="[{ prop: 'status', label: '状态', type: 'select', options: [{ label: '启用展示', value: 1 }, { label: '已下架', value: 0 }] }]"
    :columns="columns"
    :form-fields="formFields"
  />
</template>

<script setup lang="ts">
import ProCrudPage, { ColumnDef, FormFieldDef } from '@/components/ProCrudPage.vue'

const columns: ColumnDef[] = [
  { prop: 'title', label: '轮播标题', minWidth: 210, clickable: true },
  { prop: 'subtitle', label: '副标题描述', minWidth: 220 },
  { prop: 'targetType', label: '关联业务', width: 112, align: 'center' },
  { prop: 'sortOrder', label: '排序', width: 72, sortable: true, align: 'center' },
  {
    prop: 'status', label: '状态', width: 84, sortable: true, align: 'center',
    tagMap: { 1: { label: '启用中', type: 'success' }, 0: { label: '已下架', type: 'info' } }
  },
  { prop: 'createTime', label: '提交时间', width: 150, sortable: true }
]

const formFields: FormFieldDef[] = [
  { prop: 'title', label: '轮播主标题', required: true, full: true },
  { prop: 'subtitle', label: '副标题', full: true },
  { prop: 'imageUrl', label: '图片地址', defaultValue: '/images/banner-1.svg', required: true },
  {
    prop: 'targetType', label: '跳转目标', type: 'select', defaultValue: 'TOURNAMENT',
    options: [
      { label: '官方赛事 (TOURNAMENT)', value: 'TOURNAMENT' },
      { label: '认证课程 (COURSE)', value: 'COURSE' },
      { label: '会员中心 (MEMBER)', value: 'MEMBER' },
      { label: '基地入驻 (BASE)', value: 'BASE' }
    ]
  },
  { prop: 'targetId', label: '目标业务ID', type: 'number', min: 0, max: 99999, defaultValue: 1 },
  { prop: 'sortOrder', label: '排序权重', type: 'number', min: 1, max: 99, defaultValue: 1 },
  { prop: 'status', label: '发布状态', type: 'select', defaultValue: 1, options: [{ label: '立即上架', value: 1 }, { label: '暂不下架', value: 0 }] }
]
</script>
