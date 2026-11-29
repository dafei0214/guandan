<template>
  <ProCrudPage
    title="参数配置"
    api-url="/sys/configs"
    export-url="/sys/configs/export"
    export-name="系统预置参数配置表"
    search-placeholder="参数名称 / 键名 / 参数值"
    help-text="预置系统运行核心参数（包含合规敏感词库、211/985默认基地次数、满员通知开关、磁盘清理保留天数、服务自动恢复开关等），编辑保存后实时生效。"
    :perms="{ add: 'sys:config:add', edit: 'sys:config:edit', delete: 'sys:config:delete', export: 'sys:config:export' }"
    :filters="[{
      prop: 'configGroup', label: '参数分组', type: 'select',
      options: [
        { label: '系统基础', value: 'SYSTEM' },
        { label: '合规风控', value: 'COMPLIANCE' },
        { label: '认证安全', value: 'SECURITY' },
        { label: '会员权益', value: 'MEMBER' },
        { label: '运维监控', value: 'MONITOR' },
        { label: '社交微信', value: 'SOCIAL' }
      ]
    }]"
    :columns="columns"
    :form-fields="formFields"
  />
</template>

<script setup lang="ts">
import ProCrudPage, { ColumnDef, FormFieldDef } from '@/components/ProCrudPage.vue'

const columns: ColumnDef[] = [
  { prop: 'configName', label: '参数名称', minWidth: 165, sortable: true, clickable: true },
  { prop: 'configKey', label: '参数键名', minWidth: 185, sortable: true },
  { prop: 'configValue', label: '当前参数值', minWidth: 185 },
  { prop: 'configGroup', label: '分组', width: 100, sortable: true, align: 'center' },
  {
    prop: 'builtIn', label: '预置', width: 72, align: 'center',
    tagMap: { 1: { label: '系统预置', type: 'primary' }, 0: { label: '自定义', type: 'info' } }
  },
  { prop: 'remark', label: '参数说明', minWidth: 200 },
  { prop: 'createTime', label: '提交时间', width: 150, sortable: true }
]

const formFields: FormFieldDef[] = [
  { prop: 'configName', label: '参数名称', required: true },
  { prop: 'configKey', label: '参数键名', required: true, disableOnEdit: true },
  { prop: 'configValue', label: '参数键值', required: true, full: true },
  {
    prop: 'configGroup', label: '所属分组', type: 'select', defaultValue: 'SYSTEM',
    options: [
      { label: 'SYSTEM', value: 'SYSTEM' },
      { label: 'COMPLIANCE', value: 'COMPLIANCE' },
      { label: 'SECURITY', value: 'SECURITY' },
      { label: 'MEMBER', value: 'MEMBER' },
      { label: 'MARKETING', value: 'MARKETING' },
      { label: 'SOCIAL', value: 'SOCIAL' },
      { label: 'MONITOR', value: 'MONITOR' },
      { label: 'WECHAT', value: 'WECHAT' }
    ]
  },
  { prop: 'remark', label: '参数说明', type: 'textarea', full: true }
]
</script>
