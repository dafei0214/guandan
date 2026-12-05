<template>
  <div class="page">
    <!-- 查询条件 -->
    <div v-if="searchFields.length" class="gd-card search-card">
      <el-form :model="query" inline label-width="auto" class="search-form" @submit.prevent>
        <el-form-item v-for="f in visibleSearch" :key="f.prop" :label="f.label">
          <el-input v-if="!f.type || f.type === 'input'" v-model="query[f.prop]" :placeholder="'请输入' + f.label" clearable style="width:180px" @keyup.enter="search" />
          <el-select v-else-if="f.type === 'dict' || f.type === 'select'" v-model="query[f.prop]" :placeholder="'全部'" clearable style="width:180px">
            <el-option v-for="o in optionsOf(f)" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
          <el-date-picker v-else-if="f.type === 'daterange'" v-model="ranges[f.prop]" type="daterange" value-format="YYYY-MM-DD"
                          range-separator="至" start-placeholder="开始" end-placeholder="结束" style="width:240px" />
          <RemoteSelect v-else-if="remoteKinds.includes(f.type)" v-model="query[f.prop]" :kind="f.type" style="width:200px" />
          <el-input-number v-else-if="f.type === 'number'" v-model="query[f.prop]" controls-position="right" style="width:180px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="search">查询</el-button>
          <el-button icon="RefreshLeft" @click="resetQuery">重置</el-button>
          <el-button v-if="searchFields.length > foldCount" link type="primary" @click="expand = !expand">
            {{ expand ? '收起' : '展开' }}<el-icon><ArrowUp v-if="expand" /><ArrowDown v-else /></el-icon>
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 表格 -->
    <div class="gd-card table-card">
      <div class="toolbar">
        <el-button v-if="!config.noAdd && hasPerm(perm('add'))" type="primary" icon="Plus" @click="openForm()">{{ config.addText || '新增' }}</el-button>
        <el-button v-if="!config.noDelete && hasPerm(perm('remove'))" type="danger" plain icon="Delete" :disabled="!selection.length" @click="remove(selection)">批量删除</el-button>
        <el-button v-if="config.importable && hasPerm(perm('import'))" plain icon="Upload" @click="importVisible = true">导入</el-button>
        <el-button v-if="!config.noExport && hasPerm(perm('export'))" plain icon="Download" :loading="exporting" @click="exportData">导出</el-button>
        <template v-for="b in config.toolbar || []" :key="b.label">
          <el-button v-if="hasPerm(b.perm)" :type="b.type || 'default'" :plain="b.plain !== false" :icon="b.icon" @click="b.click(ctx)">{{ b.label }}</el-button>
        </template>
        <slot name="toolbar" :ctx="ctx" />
        <div class="spacer" />
        <HelpTip v-if="config.help" :content="config.help" :width="340" />
        <el-tooltip content="刷新"><el-button circle icon="Refresh" @click="load" /></el-tooltip>
      </div>
      <slot name="summary" :ctx="ctx" />
      <div class="table-wrap">
        <el-table ref="tableRef" v-loading="loading" :data="rows" height="100%" border stripe :default-sort="defaultSort"
                  @sort-change="onSort" @selection-change="s => (selection = s)">
          <el-table-column v-if="!config.noDelete" type="selection" width="44" align="center" fixed="left" />
          <el-table-column v-for="c in columns" :key="c.prop" :prop="c.prop" :label="c.label" :min-width="c.minWidth || 110"
                           :sortable="c.sortable === false || c.type === 'image' ? false : 'custom'" :align="c.align || 'left'" show-overflow-tooltip>
            <template #default="{ row }">
              <span v-if="c.link" class="link-cell" @click="openDetail(row)">{{ row[c.prop] ?? '-' }}</span>
              <DictTag v-else-if="c.dict" :type="c.dict" :value="row[c.prop]" />
              <img v-else-if="c.type === 'image'" v-show="row[c.prop]" :src="firstImg(row[c.prop])" class="thumb" />
              <span v-else-if="c.type === 'money'">{{ fmtMoney(row[c.prop]) }}</span>
              <span v-else-if="c.type === 'date'">{{ fmtTime(row[c.prop], 'YYYY-MM-DD') }}</span>
              <span v-else-if="c.formatter">{{ c.formatter(row) }}</span>
              <component :is="c.render(row)" v-else-if="c.render" />
              <span v-else>{{ row[c.prop] ?? '' }}</span>
            </template>
          </el-table-column>
          <el-table-column v-if="actionCount" label="操作" :width="actionWidth" fixed="right" align="center">
            <template #default="{ row }">
              <template v-for="a in shownActions(row)" :key="a.label">
                <el-button link :type="a.type || 'primary'" @click="a.click(row, ctx)">{{ a.label }}</el-button>
              </template>
              <el-dropdown v-if="moreActions(row).length" trigger="click" @command="a => a.click(row, ctx)">
                <el-button link type="primary" style="margin-left:8px"><el-icon><MoreFilled /></el-icon></el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item v-for="a in moreActions(row)" :key="a.label" :command="a">
                      <span :style="a.type === 'danger' ? 'color:var(--el-color-danger)' : ''">{{ a.label }}</span>
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="pager">
        <el-pagination v-model:current-page="pageNum" v-model:page-size="pageSize" :total="total" :page-sizes="[10, 20, 50, 100]"
                       :pager-count="11" background layout="total, sizes, prev, pager, next, jumper" @change="load" />
      </div>
    </div>

    <!-- 详情 -->
    <el-dialog v-model="detailVisible" :title="(config.title || '') + '详情'" :width="config.detailWidth || '900px'" :close-on-click-modal="false" draggable>
      <el-descriptions v-if="detailRow" :column="2" border class="detail-desc">
        <el-descriptions-item v-for="f in detailFields" :key="f.prop" :label="f.label" :span="f.span || (f.type === 'textarea' || f.type === 'images' || f.long ? 2 : 1)">
          <DictTag v-if="f.dict" :type="f.dict" :value="detailRow[f.prop]" />
          <div v-else-if="f.type === 'image' || f.type === 'images'" class="detail-imgs">
            <el-image v-for="u in imgs(detailRow[f.prop])" :key="u" :src="u" :preview-src-list="imgs(detailRow[f.prop])" fit="cover" preview-teleported />
            <span v-if="!imgs(detailRow[f.prop]).length" class="text-2">未上传</span>
          </div>
          <span v-else-if="f.type === 'money'">{{ fmtMoney(detailRow[f.prop]) }}</span>
          <pre v-else-if="f.type === 'code'" class="code">{{ detailRow[f.prop] }}</pre>
          <span v-else-if="f.formatter">{{ f.formatter(detailRow) }}</span>
          <span v-else style="white-space:pre-wrap">{{ detailRow[f.prop] ?? '-' }}</span>
        </el-descriptions-item>
      </el-descriptions>
      <slot name="detail" :row="detailRow" />
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button v-if="!config.noEdit && hasPerm(perm('edit')) && editable(detailRow)" type="primary" @click="detailVisible = false; openForm(detailRow)">编辑</el-button>
      </template>
    </el-dialog>

    <!-- 新增/编辑 -->
    <el-dialog v-model="formVisible" :title="(form.id ? '编辑' : (config.addText || '新增')) + (config.title || '')" :width="config.formWidth || '860px'"
               :close-on-click-modal="false" draggable @closed="formRef?.clearValidate()">
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="auto" label-position="right">
        <el-row :gutter="16">
          <template v-for="f in formFields" :key="f.prop">
            <el-col v-if="fieldShown(f)" :span="f.span || (['textarea', 'images', 'image', 'tree'].includes(f.type) ? 24 : 12)">
              <el-form-item :prop="f.prop">
                <template #label>
                  <span>{{ f.label }}</span><HelpTip v-if="f.help" :content="f.help" />
                </template>
                <el-input v-if="!f.type || f.type === 'input'" v-model="form[f.prop]" :placeholder="f.placeholder || '请输入' + f.label" :maxlength="f.maxlength" clearable :disabled="fieldDisabled(f)" />
                <el-input v-else-if="f.type === 'password'" v-model="form[f.prop]" type="password" show-password :placeholder="f.placeholder" />
                <el-input v-else-if="f.type === 'textarea'" v-model="form[f.prop]" type="textarea" :rows="f.rows || 3" :maxlength="f.maxlength || 1000" show-word-limit :placeholder="f.placeholder || '请输入' + f.label" />
                <el-input-number v-else-if="f.type === 'number'" v-model="form[f.prop]" :min="f.min ?? 0" :max="f.max" :precision="f.precision" :step="f.step || 1" controls-position="right" style="width:100%" :disabled="fieldDisabled(f)" />
                <el-select v-else-if="f.type === 'dict' || f.type === 'select'" v-model="form[f.prop]" :placeholder="'请选择' + f.label" clearable style="width:100%" :disabled="fieldDisabled(f)">
                  <el-option v-for="o in optionsOf(f)" :key="o.value" :label="o.label" :value="f.type === 'dict' ? normDictVal(o.value) : o.value" />
                </el-select>
                <el-radio-group v-else-if="f.type === 'radio'" v-model="form[f.prop]" :disabled="fieldDisabled(f)">
                  <el-radio v-for="o in optionsOf(f)" :key="o.value" :value="normDictVal(o.value)">{{ o.label }}</el-radio>
                </el-radio-group>
                <el-date-picker v-else-if="f.type === 'datetime'" v-model="form[f.prop]" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" :placeholder="'请选择' + f.label" />
                <ImageUpload v-else-if="f.type === 'image'" v-model="form[f.prop]" :limit="1" />
                <ImageUpload v-else-if="f.type === 'images'" v-model="form[f.prop]" :limit="f.limit || 6" />
                <RemoteSelect v-else-if="remoteKinds.includes(f.type)" v-model="form[f.prop]" :kind="f.type" :multiple="f.multiple" :disabled="fieldDisabled(f)" />
                <el-color-picker v-else-if="f.type === 'color'" v-model="form[f.prop]" />
                <slot v-else :name="'form-' + f.prop" :form="form" />
              </el-form-item>
            </el-col>
          </template>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 导入 -->
    <el-dialog v-model="importVisible" :title="'导入' + (config.title || '')" width="520px" :close-on-click-modal="false" @closed="importFile = null">
      <el-upload drag :auto-upload="false" :limit="1" accept=".xlsx,.xls" :on-change="f => (importFile = f.raw)" :on-remove="() => (importFile = null)">
        <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
        <div class="el-upload__text">将文件拖到此处，或<em>点击选择</em></div>
        <template #tip>
          <div class="el-upload__tip">仅支持 xlsx / xls 格式，请先
            <el-link type="primary" :underline="false" @click="downloadTemplate">下载导入模板</el-link> 按模板填写
            <HelpTip content="字典类字段（如状态、段位）可直接填写中文名称，如“正常”“黄金”；时间格式：2026-01-01 12:00:00" />
          </div>
        </template>
      </el-upload>
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" :loading="importing" :disabled="!importFile" @click="doImport">开始导入</el-button>
      </template>
    </el-dialog>
    <slot name="dialogs" :ctx="ctx" />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request, { get, post, put, del, download } from '@/api/request'
import { useDict } from '@/utils/dict'
import { hasPerm } from '@/utils/perm'
import { fmtTime, fmtMoney } from '@/utils'
import DictTag from './DictTag.vue'
import HelpTip from './HelpTip.vue'
import ImageUpload from './ImageUpload.vue'
import RemoteSelect from './RemoteSelect.vue'

const props = defineProps({ config: { type: Object, required: true } })
const config = props.config
const remoteKinds = ['member', 'base', 'event', 'course', 'match', 'cardType', 'couponTemplate', 'org', 'instructor', 'role', 'merchant']
const foldCount = config.foldCount || 4

const allDict = [...(config.columns || []), ...(config.search || []), ...(config.form || []), ...(config.detail || [])].map(f => f.dict).filter(Boolean)
const dicts = useDict(...new Set(allDict))

const query = reactive({ ...(config.defaultQuery || {}) })
const ranges = reactive({})
const expand = ref(false)
const searchFields = computed(() => config.search || [])
const visibleSearch = computed(() => (expand.value ? searchFields.value : searchFields.value.slice(0, foldCount)))
const rows = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const sort = reactive({ orderBy: '', order: '' })
const selection = ref([])
const tableRef = ref()
const columns = computed(() => config.columns)
const defaultSort = computed(() => (config.columns.some(c => c.prop === 'createTime') ? { prop: 'createTime', order: 'descending' } : undefined))

const perm = k => `${config.perm}:${k}`
const optionsOf = f => (f.dict ? dicts[f.dict] || [] : typeof f.options === 'function' ? f.options() : f.options || [])
const firstImg = v => (v ? String(v).split(',')[0] : '')
const imgs = v => (v ? String(v).split(',').filter(Boolean) : [])

function params() {
  const p = { ...query, pageNum: pageNum.value, pageSize: pageSize.value }
  for (const [k, v] of Object.entries(ranges)) {
    if (v && v.length === 2) { p[k + 'Begin'] = v[0]; p[k + 'End'] = v[1] }
  }
  if (sort.orderBy) { p.orderBy = sort.orderBy; p.order = sort.order }
  Object.keys(p).forEach(k => (p[k] === '' || p[k] === null || p[k] === undefined) && delete p[k])
  return p
}

// 仅对纯数字字典值转 Number，避免字符串枚举被强转为 NaN
const normDictVal = v => (typeof v === 'number' ? v : /^-?\d+$/.test(String(v ?? '').trim()) ? Number(v) : v)

async function load() {
  loading.value = true
  try {
    const r = await get(config.api + '/page', params())
    rows.value = r.data.records
    total.value = r.data.total
    config.afterLoad && config.afterLoad(rows.value)
  } finally { loading.value = false }
}
function search() { pageNum.value = 1; load() }
function resetQuery() {
  Object.keys(query).forEach(k => delete query[k])
  Object.assign(query, config.defaultQuery || {})
  Object.keys(ranges).forEach(k => delete ranges[k])
  search()
}
function onSort({ prop, order }) {
  sort.orderBy = order ? prop : ''
  sort.order = order === 'ascending' ? 'asc' : order === 'descending' ? 'desc' : ''
  load()
}

// 操作列
const editable = row => !config.canEdit || config.canEdit(row)
function allActions(row) {
  const list = []
  if (!config.noDetail) list.push({ label: '详情', click: openDetail })
  if (!config.noEdit && hasPerm(perm('edit')) && editable(row)) list.push({ label: '编辑', click: r => openForm(r) })
  for (const a of config.actions || []) {
    if (!hasPerm(a.perm)) continue
    if (a.show && !a.show(row)) continue
    list.push(a)
  }
  if (!config.noDelete && hasPerm(perm('remove')) && (!config.canDelete || config.canDelete(row))) list.push({ label: '删除', type: 'danger', click: r => remove([r]) })
  return list
}
const maxShown = config.maxShown || 3
const shownActions = row => { const a = allActions(row); return a.length > maxShown + 1 ? a.slice(0, maxShown) : a }
const moreActions = row => { const a = allActions(row); return a.length > maxShown + 1 ? a.slice(maxShown) : [] }
const actionCount = computed(() => 1)
const actionWidth = computed(() => {
  const n = Math.min(maxShown + 1, 1 + (config.noEdit ? 0 : 1) + (config.noDelete ? 0 : 1) + (config.actions || []).length)
  return config.actionWidth || Math.max(110, n * 52 + 20)
})

// 详情
const detailVisible = ref(false)
const detailRow = ref(null)
const detailFields = computed(() => {
  if (config.detail) return config.detail
  const seen = new Set()
  return [...config.columns, ...(config.form || [])].filter(f => f.prop && !f.noDetail && !['password'].includes(f.type) && !seen.has(f.prop) && seen.add(f.prop))
})
async function openDetail(row) {
  try {
    const r = await get(`${config.api}/${row.id}`)
    detailRow.value = r.data
  } catch { detailRow.value = row }
  detailVisible.value = true
  config.onDetail?.(detailRow.value)
}

// 表单
const formVisible = ref(false)
const formRef = ref()
const form = ref({})
const saving = ref(false)
const formFields = computed(() => config.form || [])
const fieldShown = f => (!f.addOnly || !form.value.id) && (!f.editOnly || form.value.id) && (!f.show || f.show(form.value))
const fieldDisabled = f => (f.lockOnEdit && !!form.value.id) || (f.disabled && f.disabled(form.value))
const formRules = computed(() => {
  const r = {}
  for (const f of formFields.value) {
    const list = []
    if (f.required) list.push({ required: true, message: `请${['dict', 'select', 'datetime', 'image', 'images', 'radio'].includes(f.type) || remoteKinds.includes(f.type) ? '选择' : '填写'}${f.label}`, trigger: ['blur', 'change'] })
    if (f.rules) list.push(...f.rules)
    if (list.length) r[f.prop] = list
  }
  return r
})
async function openForm(row) {
  if (row) {
    const r = await get(`${config.api}/${row.id}`)
    form.value = { ...r.data }
  } else {
    form.value = JSON.parse(JSON.stringify(config.defaults || {}))
  }
  config.beforeOpen && config.beforeOpen(form.value, !row)
  formVisible.value = true
}
async function submit() {
  await formRef.value.validate()
  saving.value = true
  try {
    const data = { ...form.value }
    config.beforeSubmit && config.beforeSubmit(data, !data.id)
    const r = data.id ? await put(config.api, data) : await post(config.api, data)
    ElMessage.success(r.msg || '保存成功')
    formVisible.value = false
    load()
  } finally { saving.value = false }
}

async function remove(list) {
  const name = config.nameField ? list.map(r => r[config.nameField]).slice(0, 3).join('、') + (list.length > 3 ? ' 等' : '') : `${list.length} 条数据`
  try {
    await ElMessageBox.confirm(`确定删除【${name}】吗？删除后不可恢复。`, '删除确认', { type: 'warning', closeOnClickModal: false })
  } catch { return }
  const r = await del(`${config.api}/${list.map(x => x.id).join(',')}`)
  ElMessage.success(r.msg || '删除成功')
  if (rows.value.length === list.length && pageNum.value > 1) pageNum.value--
  load()
}

// 导入导出
const exporting = ref(false)
async function exportData() {
  exporting.value = true
  try { const p = params(); delete p.pageNum; delete p.pageSize; await download(config.api + '/export', p) } finally { exporting.value = false }
}
const importVisible = ref(false)
const importFile = ref(null)
const importing = ref(false)
const downloadTemplate = () => download(config.api + '/template')
async function doImport() {
  const fd = new FormData()
  fd.append('file', importFile.value)
  importing.value = true
  try {
    const r = await request.post(config.api + '/import', fd)
    ElMessage.success(r.msg)
    importVisible.value = false
    search()
  } finally { importing.value = false }
}

const ctx = { load, search, openDetail, openForm, remove, query, rows, selection, get, post, put, del }
defineExpose(ctx)
onMounted(load)
</script>

<style scoped>
.search-form :deep(.el-form-item) { margin-bottom: 14px; margin-right: 18px; }
.detail-imgs { display: flex; gap: 8px; flex-wrap: wrap; }
.detail-imgs .el-image { width: 90px; height: 90px; border-radius: 6px; }
.code { margin: 0; max-height: 260px; overflow: auto; font-size: 12px; white-space: pre-wrap; word-break: break-all; }
</style>
