<template>
  <div class="single-screen-page">
    <!-- 顶部筛选栏 -->
    <div class="filter-bar">
      <div class="filter-left">
        <el-input
          v-model="query.keyword"
          :placeholder="searchPlaceholder || '请输入关键字搜索'"
          clearable
          style="width: 190px"
          @keyup.enter="search"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>

        <template v-for="f in filters" :key="f.prop">
          <el-select
            v-if="f.type === 'select'"
            v-model="query[f.prop]"
            :placeholder="f.label"
            clearable
            style="width: 132px"
            @change="search"
          >
            <el-option v-for="op in f.options || []" :key="op.value" :label="op.label" :value="op.value" />
          </el-select>
          <el-input
            v-else
            v-model="query[f.prop]"
            :placeholder="f.label"
            clearable
            style="width: 130px"
            @keyup.enter="search"
          />
        </template>

        <el-button type="primary" @click="search"><el-icon><Search /></el-icon>查询</el-button>
        <el-button @click="reset"><el-icon><Refresh /></el-icon>重置</el-button>
        <HelpTip v-if="helpText" :title="title + '说明'" :content="helpText" :width="300" />
      </div>

      <div class="filter-right">
        <slot name="toolbar-extra" :reload="loadData" />
        <el-button v-if="canAdd" type="primary" v-perm="perms?.add" @click="openForm()">
          <el-icon><Plus /></el-icon>{{ addText || '新增' }}
        </el-button>
        <el-button v-if="templateUrl" v-perm="perms?.import" @click="downloadTemplate">
          <el-icon><Document /></el-icon>下载模板
        </el-button>
        <el-upload
          v-if="importUrl"
          v-perm="perms?.import"
          :show-file-list="false"
          :http-request="handleImport"
          accept=".xlsx,.xls"
          style="display: inline-flex"
        >
          <el-button><el-icon><Upload /></el-icon>Excel导入</el-button>
        </el-upload>
        <el-button v-if="exportUrl" v-perm="perms?.export" @click="handleExport">
          <el-icon><Download /></el-icon>导出
        </el-button>
      </div>
    </div>

    <!-- 弹性单屏表格区（杜绝横向与页面级竖向滚动条） -->
    <div class="table-panel">
      <div class="table-holder">
        <el-table
          v-loading="loading"
          :data="rows"
          height="100%"
          stripe
          border
          style="width: 100%"
          :default-sort="{ prop: 'createTime', order: 'descending' }"
          @sort-change="onSortChange"
        >
          <!-- ID列：可点击弹出详情页 -->
          <el-table-column prop="id" label="ID" width="70" sortable="custom" align="center">
            <template #default="{ row }">
              <span class="clickable-link tabular-num" @click="openDetail(row)">{{ row.id }}</span>
            </template>
          </el-table-column>

          <!-- 动态均匀分布字段列 -->
          <el-table-column
            v-for="col in columns"
            :key="col.prop"
            :prop="col.prop"
            :label="col.label"
            :min-width="col.minWidth || 110"
            :width="col.width"
            :sortable="col.sortable ? 'custom' : false"
            :align="col.align || 'left'"
            show-overflow-tooltip
          >
            <template #default="{ row }">
              <!-- 名称列点击弹出详情页 -->
              <span v-if="col.clickable" class="clickable-link" @click="openDetail(row)">
                {{ row[col.prop] }}
              </span>
              <!-- 标签枚举 -->
              <el-tag
                v-else-if="col.tagMap"
                size="small"
                :type="(col.tagMap[row[col.prop]]?.type as any) || 'info'"
                effect="light"
              >
                {{ col.tagMap[row[col.prop]]?.label ?? row[col.prop] }}
              </el-tag>
              <!-- 自定义格式化 -->
              <span v-else>{{ col.formatter ? col.formatter(row) : formatCell(row[col.prop]) }}</span>
            </template>
          </el-table-column>

          <!-- 操作栏：高频按钮直接可见，其余收进 ... 下拉菜单 -->
          <el-table-column label="操作" :width="actionWidth || 170" align="center" fixed="right">
            <template #default="{ row }">
              <div class="action-cell">
                <el-button link type="primary" size="small" @click="openDetail(row)">详情</el-button>
                <el-button
                  v-if="canEdit && auth.hasPerm(perms?.edit)"
                  link
                  type="primary"
                  size="small"
                  @click="openForm(row)"
                >编辑</el-button>

                <template v-for="act in inlineActions(row)" :key="act.key">
                  <el-button
                    v-if="!act.perm || auth.hasPerm(act.perm)"
                    link
                    :type="(act.type as any) || 'primary'"
                    size="small"
                    @click="act.handler(row, loadData)"
                  >{{ act.label }}</el-button>
                </template>

                <el-dropdown v-if="overflowActions(row).length > 0" trigger="click" @command="(k: string) => triggerOverflow(k, row)">
                  <el-button link type="info" size="small" title="更多操作">•••</el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item
                        v-for="act in overflowActions(row)"
                        :key="act.key"
                        :command="act.key"
                      >
                        {{ act.label }}
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <RichPagination
        v-model:page-num="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        @change="loadData"
      />
    </div>

    <!-- 详情弹窗（加宽展示，点击外部遮罩不关闭） -->
    <el-dialog
      v-model="detailVisible"
      :title="title + ' · 完整详情'"
      width="860px"
      :close-on-click-modal="false"
      class="wide-dialog"
    >
      <div class="detail-grid" v-if="detailRow">
        <div class="detail-item">
          <span class="detail-label">记录 ID</span>
          <span class="detail-val tabular-num">{{ detailRow.id }}</span>
        </div>
        <div
          v-for="df in effectiveDetailFields"
          :key="df.prop"
          class="detail-item"
          :class="{ full: df.full }"
        >
          <span class="detail-label">{{ df.label }}</span>
          <span class="detail-val">{{ df.formatter ? df.formatter(detailRow) : formatCell(detailRow[df.prop]) }}</span>
        </div>
      </div>
      <slot name="detail-extra" :row="detailRow" />
      <template #footer>
        <el-button type="primary" @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 新增/编辑宽幅多列弹窗（点击外部遮罩不关闭） -->
    <el-dialog
      v-model="formVisible"
      :title="(editingId ? '编辑' : '新增') + title"
      width="880px"
      :close-on-click-modal="false"
      class="wide-dialog"
    >
      <el-form :model="formData" label-width="104px">
        <el-row :gutter="18">
          <el-col
            v-for="ff in formFields"
            :key="ff.prop"
            :span="ff.full ? 24 : 12"
          >
            <el-form-item :label="ff.label" :required="ff.required">
              <el-select
                v-if="ff.type === 'select'"
                v-model="formData[ff.prop]"
                :multiple="ff.multiple"
                :placeholder="'请选择' + ff.label"
                style="width: 100%"
              >
                <el-option v-for="op in ff.options || []" :key="op.value" :label="op.label" :value="op.value" />
              </el-select>
              <el-input-number
                v-else-if="ff.type === 'number'"
                v-model="formData[ff.prop]"
                :min="ff.min"
                :max="ff.max"
                :step="ff.step || 1"
                style="width: 100%"
              />
              <el-date-picker
                v-else-if="ff.type === 'datetime'"
                v-model="formData[ff.prop]"
                type="datetime"
                value-format="YYYY-MM-DDTHH:mm:ss"
                placeholder="选择日期时间"
                style="width: 100%"
              />
              <el-input
                v-else-if="ff.type === 'textarea'"
                v-model="formData[ff.prop]"
                type="textarea"
                :rows="3"
                :placeholder="'请输入' + ff.label"
              />
              <el-input
                v-else
                v-model="formData[ff.prop]"
                :disabled="Boolean(editingId && ff.disableOnEdit)"
                :placeholder="ff.placeholder || ('请输入' + ff.label)"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request, { downloadFile } from '@/utils/request'
import { useAuthStore } from '@/stores/auth'
import HelpTip from '@/components/HelpTip.vue'
import RichPagination from '@/components/RichPagination.vue'

export interface ColumnDef {
  prop: string
  label: string
  width?: number
  minWidth?: number
  sortable?: boolean
  clickable?: boolean
  align?: 'left' | 'center' | 'right'
  tagMap?: Record<any, { label: string; type?: string }>
  formatter?: (row: any) => string
}

export interface FilterDef {
  prop: string
  label: string
  type?: 'input' | 'select'
  options?: { label: string; value: any }[]
}

export interface FormFieldDef {
  prop: string
  label: string
  type?: 'input' | 'textarea' | 'number' | 'select' | 'datetime'
  required?: boolean
  full?: boolean
  defaultValue?: any
  options?: { label: string; value: any }[]
  multiple?: boolean
  min?: number
  max?: number
  step?: number
  disableOnEdit?: boolean
  placeholder?: string
}

export interface ExtraActionDef {
  key: string
  label: string
  type?: string
  perm?: string
  show?: (row: any) => boolean
  handler: (row: any, reload: () => void) => void
}

const props = withDefaults(defineProps<{
  title: string
  apiUrl: string
  detailUrl?: string
  templateUrl?: string
  importUrl?: string
  exportUrl?: string
  exportName?: string
  searchPlaceholder?: string
  helpText?: string
  addText?: string
  actionWidth?: number
  canAdd?: boolean
  canEdit?: boolean
  canDelete?: boolean
  perms?: { add?: string; edit?: string; delete?: string; import?: string; export?: string }
  filters?: FilterDef[]
  columns: ColumnDef[]
  detailFields?: { prop: string; label: string; full?: boolean; formatter?: (row: any) => string }[]
  formFields?: FormFieldDef[]
  extraActions?: ExtraActionDef[]
  beforeSubmit?: (data: any, isEdit: boolean) => any
}>(), {
  canAdd: true,
  canEdit: true,
  canDelete: true,
  filters: () => [],
  formFields: () => [],
  extraActions: () => []
})

const auth = useAuthStore()
const loading = ref(false)
const saving = ref(false)
const rows = ref<any[]>([])
const total = ref(0)

const query = reactive<Record<string, any>>({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  sortField: 'createTime',
  sortOrder: 'desc'
})

const detailVisible = ref(false)
const detailRow = ref<any>(null)
const formVisible = ref(false)
const editingId = ref<number | null>(null)
const formData = reactive<Record<string, any>>({})

const effectiveDetailFields = computed(() => {
  if (props.detailFields && props.detailFields.length > 0) return props.detailFields
  return props.columns.map((c) => ({
    prop: c.prop,
    label: c.label,
    formatter: c.formatter || (c.tagMap ? (r: any) => c.tagMap![r[c.prop]]?.label ?? r[c.prop] : undefined)
  }))
})

function formatCell(v: any) {
  if (v === null || v === undefined || v === '') return '-'
  if (typeof v === 'string' && /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}/.test(v)) {
    return v.replace('T', ' ').slice(0, 19)
  }
  return String(v)
}

async function loadData() {
  loading.value = true
  try {
    const params: Record<string, any> = {}
    for (const [k, v] of Object.entries(query)) {
      if (v !== '' && v !== null && v !== undefined) params[k] = v
    }
    const res: any = await request.get(props.apiUrl, { params })
    rows.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  query.pageNum = 1
  loadData()
}

function reset() {
  query.keyword = ''
  props.filters.forEach((f) => { query[f.prop] = undefined })
  query.pageNum = 1
  query.sortField = 'createTime'
  query.sortOrder = 'desc'
  loadData()
}

function onSortChange({ prop, order }: any) {
  if (!order) {
    query.sortField = 'createTime'
    query.sortOrder = 'desc'
  } else {
    query.sortField = prop
    query.sortOrder = order === 'ascending' ? 'asc' : 'desc'
  }
  loadData()
}

async function openDetail(row: any) {
  if (props.detailUrl) {
    const res: any = await request.get(props.detailUrl.replace(':id', String(row.id)))
    detailRow.value = res.data || row
  } else {
    detailRow.value = row
  }
  detailVisible.value = true
}

function openForm(row?: any) {
  Object.keys(formData).forEach((k) => delete formData[k])
  if (row) {
    editingId.value = row.id
    Object.assign(formData, JSON.parse(JSON.stringify(row)))
  } else {
    editingId.value = null
    props.formFields.forEach((f) => {
      formData[f.prop] = f.defaultValue !== undefined ? f.defaultValue : (f.multiple ? [] : '')
    })
  }
  formVisible.value = true
}

async function submitForm() {
  for (const f of props.formFields) {
    if (f.required && (formData[f.prop] === '' || formData[f.prop] === null || formData[f.prop] === undefined)) {
      ElMessage.warning(`请填写${f.label}`)
      return
    }
  }
  saving.value = true
  try {
    const payload = props.beforeSubmit ? props.beforeSubmit({ ...formData }, Boolean(editingId.value)) : { ...formData }
    if (editingId.value) {
      await request.put(`${props.apiUrl}/${editingId.value}`, payload)
      ElMessage.success('更新成功')
    } else {
      await request.post(props.apiUrl, payload)
      ElMessage.success('新增成功')
    }
    formVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

async function confirmDelete(row: any) {
  await ElMessageBox.confirm(`确定要删除该条${props.title}记录 (ID: ${row.id}) 吗？`, '删除确认', {
    confirmButtonText: '确认删除',
    cancelButtonText: '取消',
    type: 'warning',
    closeOnClickModal: false
  })
  await request.delete(`${props.apiUrl}/${row.id}`)
  ElMessage.success('删除成功')
  loadData()
}

// 最多在行内直接显示前 3 个动作（详情 + 编辑 + 1个扩展或删除），多余项自动收进 ... 下拉菜单
function allRowActions(row: any): ExtraActionDef[] {
  const list: ExtraActionDef[] = []
  for (const a of props.extraActions) {
    if ((!a.show || a.show(row)) && (!a.perm || auth.hasPerm(a.perm))) {
      list.push(a)
    }
  }
  if (props.canDelete && auth.hasPerm(props.perms?.delete)) {
    list.push({
      key: '__delete',
      label: '删除',
      type: 'danger',
      handler: (r) => confirmDelete(r)
    })
  }
  return list
}

function inlineActions(row: any) {
  const usedSlots = 1 + (props.canEdit && auth.hasPerm(props.perms?.edit) ? 1 : 0)
  const remain = Math.max(0, 3 - usedSlots)
  const list = allRowActions(row)
  return list.length <= remain ? list : list.slice(0, remain)
}

function overflowActions(row: any) {
  const usedSlots = 1 + (props.canEdit && auth.hasPerm(props.perms?.edit) ? 1 : 0)
  const remain = Math.max(0, 3 - usedSlots)
  const list = allRowActions(row)
  return list.length <= remain ? [] : list.slice(remain)
}

function triggerOverflow(key: string, row: any) {
  const found = allRowActions(row).find((a) => a.key === key)
  found?.handler(row, loadData)
}

function downloadTemplate() {
  if (props.templateUrl) {
    downloadFile(props.templateUrl, `${props.title}导入模板.xlsx`)
  }
}

async function handleImport(opt: any) {
  const fd = new FormData()
  fd.append('file', opt.file)
  const res: any = await request.post(props.importUrl!, fd)
  ElMessage.success(res.message || '导入成功')
  loadData()
}

function handleExport() {
  if (props.exportUrl) {
    downloadFile(props.exportUrl, `${props.exportName || props.title}.xlsx`, { keyword: query.keyword })
  }
}

defineExpose({ loadData, openDetail, openForm })
onMounted(loadData)
</script>
