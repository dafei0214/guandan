<template>
  <div class="single-screen-page">
    <ProCrudPage
      title="数据字典"
      api-url="/sys/dicts"
      export-url="/sys/dicts/export"
      export-name="系统数据字典清单"
      search-placeholder="字典名称 / 字典编码"
      help-text="维护系统枚举字典（如竞技段位、会员卡种、基地状态等）。点击操作栏「配置字典项」可管理该字典下的全部键值。"
      :perms="{ add: 'sys:dict:add', edit: 'sys:dict:edit', delete: 'sys:dict:delete', export: 'sys:dict:export' }"
      :filters="[{ prop: 'status', label: '状态', type: 'select', options: [{ label: '正常', value: 1 }, { label: '停用', value: 0 }] }]"
      :columns="columns"
      :form-fields="formFields"
      :extra-actions="extraActions"
      :action-width="210"
    />

    <!-- 字典数据项管理弹窗（点击外部区域不关闭） -->
    <el-dialog
      v-model="itemVisible"
      :title="`字典数据项管理 · ${currentDict?.dictName || ''} (${currentDict?.dictType || ''})`"
      width="900px"
      :close-on-click-modal="false"
      class="wide-dialog"
    >
      <div style="display: flex; gap: 8px; margin-bottom: 10px">
        <el-input v-model="newItem.dictLabel" placeholder="标签名(如:竞技七段)" style="width: 170px" />
        <el-input v-model="newItem.dictValue" placeholder="键值(如:7)" style="width: 130px" />
        <el-select v-model="newItem.cssClass" style="width: 115px">
          <el-option value="primary" label="蓝色标签" />
          <el-option value="success" label="绿色标签" />
          <el-option value="warning" label="金色标签" />
          <el-option value="danger" label="红色标签" />
          <el-option value="info" label="灰色标签" />
        </el-select>
        <el-input-number v-model="newItem.sortOrder" :min="1" :max="99" style="width: 96px" />
        <el-button type="primary" @click="addItem">添加字典项</el-button>
      </div>
      <el-table :data="dictItems" border stripe height="340px">
        <el-table-column prop="id" label="ID" width="65" align="center" />
        <el-table-column prop="dictLabel" label="展示标签" min-width="140">
          <template #default="{ row }">
            <el-tag size="small" :type="(row.cssClass as any) || 'info'">{{ row.dictLabel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="dictValue" label="字典键值" min-width="120" />
        <el-table-column prop="sortOrder" label="排序" width="75" align="center" />
        <el-table-column prop="status" label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '正常' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90" align="center">
          <template #default="{ row }">
            <el-button link type="danger" size="small" @click="delItem(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button type="primary" @click="itemVisible = false">完成关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import ProCrudPage, { ColumnDef, ExtraActionDef, FormFieldDef } from '@/components/ProCrudPage.vue'

const itemVisible = ref(false)
const currentDict = ref<any>(null)
const dictItems = ref<any[]>([])
const newItem = reactive({ dictLabel: '', dictValue: '', cssClass: 'primary', sortOrder: 1 })

const columns: ColumnDef[] = [
  { prop: 'dictName', label: '字典名称', minWidth: 160, sortable: true, clickable: true },
  { prop: 'dictType', label: '字典编码', minWidth: 160, sortable: true },
  { prop: 'remark', label: '用途说明', minWidth: 220 },
  {
    prop: 'status', label: '状态', width: 80, sortable: true, align: 'center',
    tagMap: { 1: { label: '正常', type: 'success' }, 0: { label: '停用', type: 'danger' } }
  },
  { prop: 'createTime', label: '提交时间', width: 155, sortable: true }
]

const formFields: FormFieldDef[] = [
  { prop: 'dictName', label: '字典名称', required: true },
  { prop: 'dictType', label: '字典编码', required: true, disableOnEdit: true },
  { prop: 'status', label: '状态', type: 'select', defaultValue: 1, options: [{ label: '正常', value: 1 }, { label: '停用', value: 0 }] },
  { prop: 'remark', label: '备注说明', full: true }
]

const extraActions: ExtraActionDef[] = [
  {
    key: 'items',
    label: '配置字典项',
    type: 'success',
    handler: async (row) => {
      currentDict.value = row
      itemVisible.value = true
      await loadItems()
    }
  }
]

async function loadItems() {
  const res: any = await request.get(`/sys/dicts/${currentDict.value.dictType}/data`)
  dictItems.value = res.data || []
}

async function addItem() {
  if (!newItem.dictLabel || !newItem.dictValue) {
    ElMessage.warning('请填写标签名和键值')
    return
  }
  await request.post('/sys/dicts/data', { ...newItem, dictType: currentDict.value.dictType, status: 1 })
  ElMessage.success('字典项已添加')
  newItem.dictLabel = ''
  newItem.dictValue = ''
  loadItems()
}

async function delItem(id: number) {
  await request.delete(`/sys/dicts/data/${id}`)
  ElMessage.success('已删除')
  loadItems()
}
</script>
