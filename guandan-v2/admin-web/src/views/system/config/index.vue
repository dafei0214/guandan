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
  title: '参数配置', api: '/admin/system/config', perm: 'system:config', importable: true, nameField: 'configName',
  help: '系统预置参数可在此调整，保存后立即生效（自动刷新缓存）。系统内置参数不可删除、键名不可修改。',
  search: [{ prop: 'configName', label: '参数名称' }, { prop: 'configKey', label: '参数键名' }, { prop: 'configGroup', label: '分组' }, { prop: 'configType', label: '系统内置', type: 'dict', dict: 'sys_yes_no' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'configName', label: '参数名称', link: true, minWidth: 160 }, { prop: 'configKey', label: '参数键名', minWidth: 190 },
    { prop: 'configValue', label: '参数键值', minWidth: 200 }, { prop: 'configGroup', label: '分组', minWidth: 80 }, { prop: 'configType', label: '内置', dict: 'sys_yes_no', minWidth: 70 },
    { prop: 'remark', label: '备注', minWidth: 200 }, { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'configName', label: '参数名称', required: true }, { prop: 'configKey', label: '参数键名', required: true, disabled: f => f.configType === 1 },
    { prop: 'configValue', label: '参数键值', type: 'textarea', required: true }, { prop: 'configGroup', label: '分组' },
    { prop: 'configType', label: '系统内置', type: 'radio', dict: 'sys_yes_no' }, { prop: 'remark', label: '备注', type: 'textarea' }
  ],
  defaults: { configType: 0 },
  canDelete: r => r.configType !== 1,
  toolbar: [{ label: '刷新缓存', perm: 'system:config:edit', icon: 'Refresh', click: async c => { const r = await c.del('/admin/system/config/refreshCache'); ElMessage.success(r.msg) } }]
}
</script>
