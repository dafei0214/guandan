<template>
  <ProCrudPage
    title="合作基地"
    api-url="/biz/bases"
    detail-url="/biz/bases/:id"
    template-url="/biz/bases/template"
    import-url="/biz/bases/import"
    export-url="/biz/bases/export"
    export-name="官方合作基地清单"
    search-placeholder="基地名称 / 地址 / 负责人"
    help-text="官方录入与维护合作竞技基地信息（含名称、地址、经纬度、桌数、营业时间）。支持下载模板批量Excel导入及全量导出。"
    :perms="{ add: 'base:add', edit: 'base:edit', delete: 'base:delete', import: 'base:import', export: 'base:export' }"
    :filters="[
      { prop: 'city', label: '城市' },
      { prop: 'status', label: '营业状态', type: 'select', options: [{ label: '营业中', value: 1 }, { label: '停业维护', value: 0 }] },
      { prop: 'recommendFlag', label: '首页推荐', type: 'select', options: [{ label: '推荐基地', value: 1 }, { label: '普通基地', value: 0 }] }
    ]"
    :columns="columns"
    :form-fields="formFields"
  />
</template>

<script setup lang="ts">
import ProCrudPage, { ColumnDef, FormFieldDef } from '@/components/ProCrudPage.vue'

const columns: ColumnDef[] = [
  { prop: 'baseName', label: '基地名称', minWidth: 170, sortable: true, clickable: true },
  { prop: 'city', label: '城市', width: 88, sortable: true },
  { prop: 'address', label: '详细地址', minWidth: 190 },
  { prop: 'longitude', label: '经纬度', minWidth: 148, formatter: (r) => `${r.longitude || '-'}, ${r.latitude || '-'}` },
  { prop: 'contactName', label: '负责人', width: 88 },
  { prop: 'tableCount', label: '桌数', width: 70, sortable: true, align: 'center' },
  { prop: 'rating', label: '评分', width: 70, sortable: true, align: 'center' },
  {
    prop: 'status', label: '状态', width: 82, sortable: true, align: 'center',
    tagMap: { 1: { label: '营业中', type: 'success' }, 0: { label: '停业', type: 'info' } }
  },
  { prop: 'createTime', label: '提交时间', width: 150, sortable: true }
]

const formFields: FormFieldDef[] = [
  { prop: 'baseName', label: '基地名称', required: true },
  { prop: 'city', label: '所在城市', required: true, defaultValue: '南京市' },
  { prop: 'address', label: '详细地址', required: true, full: true },
  { prop: 'longitude', label: '经度', defaultValue: 118.796877 },
  { prop: 'latitude', label: '纬度', defaultValue: 32.060255 },
  { prop: 'contactName', label: '负责人姓名' },
  { prop: 'contactPhone', label: '联系电话' },
  { prop: 'tableCount', label: '竞技牌桌数', type: 'number', min: 1, max: 200, defaultValue: 14 },
  { prop: 'openHours', label: '营业时间', defaultValue: '09:00-22:30' },
  { prop: 'recommendFlag', label: '首页推荐', type: 'select', defaultValue: 1, options: [{ label: '首页推荐展示', value: 1 }, { label: '常规展示', value: 0 }] },
  { prop: 'status', label: '营业状态', type: 'select', defaultValue: 1, options: [{ label: '正常营业', value: 1 }, { label: '停业维护', value: 0 }] },
  { prop: 'intro', label: '基地简介', type: 'textarea', full: true }
]
</script>
