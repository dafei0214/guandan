<template>
  <CrudPage ref="crud" :config="config">
    <template #dialogs>
      <el-dialog v-model="dataVisible" :title="'字典数据 - ' + cur.dictName + '（' + cur.dictType + '）'" width="1100px" :close-on-click-modal="false" destroy-on-close class="dict-dialog">
        <div style="height:62vh"><CrudPage v-if="dataVisible" :config="dataConfig" /></div>
      </el-dialog>
    </template>
  </CrudPage>
</template>
<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { clearDictCache } from '@/utils/dict'
const crud = ref()
const dataVisible = ref(false)
const cur = reactive({ dictName: '', dictType: '' })
const config = {
  title: '字典类型', api: '/admin/system/dict/type', perm: 'system:dict', importable: true, nameField: 'dictName',
  help: '字典用于维护下拉选项与状态标签（如段位、约局状态）。点击“字典数据”维护具体选项，标签样式决定列表中的颜色。',
  search: [{ prop: 'dictName', label: '字典名称' }, { prop: 'dictType', label: '字典类型' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'dictName', label: '字典名称', link: true }, { prop: 'dictType', label: '字典类型', minWidth: 180 },
    { prop: 'status', label: '状态', dict: 'sys_normal_disable' }, { prop: 'remark', label: '备注', minWidth: 180 }, { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'dictName', label: '字典名称', required: true }, { prop: 'dictType', label: '字典类型', required: true, help: '修改字典类型会同步更新其下数据' },
    { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' }, { prop: 'remark', label: '备注', type: 'textarea' }
  ],
  defaults: { status: 0 },
  actions: [{ label: '字典数据', perm: 'system:dict:list', click: r => { cur.dictName = r.dictName; cur.dictType = r.dictType; dataVisible.value = true } }],
  toolbar: [{ label: '刷新缓存', perm: 'system:dict:edit', icon: 'Refresh', click: async c => { const r = await c.del('/admin/system/dict/type/refreshCache'); clearDictCache(); ElMessage.success(r.msg) } }]
}
const dataConfig = computed(() => ({
  title: '字典数据', api: '/admin/system/dict/data', perm: 'system:dict', importable: true, nameField: 'dictLabel',
  defaultQuery: { dictType: cur.dictType }, foldCount: 3,
  search: [{ prop: 'dictLabel', label: '字典标签' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'dictLabel', label: '字典标签', link: true }, { prop: 'dictValue', label: '字典键值' },
    { prop: 'tagType', label: '标签样式' }, { prop: 'sort', label: '排序', minWidth: 70 }, { prop: 'status', label: '状态', dict: 'sys_normal_disable' }, { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'dictType', label: '字典类型', disabled: () => true }, { prop: 'dictLabel', label: '字典标签', required: true }, { prop: 'dictValue', label: '字典键值', required: true },
    { prop: 'tagType', label: '标签样式', type: 'select', options: ['primary', 'success', 'warning', 'danger', 'info'].map(v => ({ label: v, value: v })) },
    { prop: 'sort', label: '排序', type: 'number' }, { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' }, { prop: 'remark', label: '备注', type: 'textarea' }
  ],
  defaults: { dictType: cur.dictType, status: 0, sort: 0 },
  afterLoad: () => clearDictCache()
}))
</script>
