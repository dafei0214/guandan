<template>
  <CrudPage ref="crud" :config="config" />
  <el-dialog v-model="prev.visible" :title="prev.doc?.title || '文档预览'" width="860px" draggable>
    <div v-if="prev.doc" class="doc-meta">
      <el-tag v-if="prev.doc.docCode" size="small" type="info">{{ prev.doc.docCode }}</el-tag>
      <el-tag size="small" type="warning">{{ { COMMON: '通用口径', CN_STD: '国标试行', INTL_2026: '国际版39条' }[prev.doc.rulePack] || prev.doc.rulePack }}</el-tag>
      <span>{{ prev.doc.authorOrg }}</span>
      <span>版本 {{ prev.doc.version }}</span>
      <span>已索引 {{ prev.doc.chunkCount || 0 }} 个切片</span>
    </div>
    <div class="doc-body">{{ prev.doc?.contentMd || '暂无正文' }}</div>
    <template #footer>
      <el-button @click="prev.visible = false">关闭</el-button>
      <el-button type="primary" @click="doReindex(prev.doc)">重新切片索引</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { get, post } from '@/api/request'

const crud = ref()
const cats = reactive([])
get('/admin/gd/kbCategory/list').then(r => {
  const rows = Array.isArray(r.data) ? r.data : (r.data?.rows || [])
  cats.push(...rows.map(c => ({ label: c.name, value: c.id })))
})

const prev = reactive({ visible: false, doc: null })
async function openPreview(r) {
  const res = await get(`/admin/gd/kbDoc/${r.id}`)
  prev.doc = res.data || r
  prev.visible = true
}
async function doReindex(r) {
  await ElMessageBox.confirm(`将按章/节/条款自动重新切分「${r.title}」并重建 MySQL ngram 全文检索索引，供 AI 助手即时引用，是否继续？`, '一键切片索引', { type: 'info' })
  const res = await post(`/admin/gd/kbDoc/${r.id}/reindex`)
  ElMessage.success(res.msg || '切片索引完成')
  crud.value?.load?.()
  if (prev.visible && prev.doc?.id === r.id) prev.doc.chunkCount = res.data
}

const config = {
  title: '权威知识库', api: '/admin/gd/kbDoc', perm: 'gd:kbDoc', nameField: 'title', formWidth: '940px',
  help: '已内置 8 份权威规则/判罚/技巧/积分/等级/导师/方案全文 + 4 篇科普专题 + 官方《山城约掼俱乐部简介》（编号 SCYG-ABOUT-001，编辑后 H5 首页与「关于山城约掼」页实时同步）。修改正文后请点击「切片索引」同步 AI 问答语料。',
  search: [
    { prop: 'title', label: '文档标题' },
    { prop: 'categoryId', label: '分类', type: 'select', options: () => cats },
    { prop: 'rulePack', label: '规则口径', type: 'dict', dict: 'gd_kb_rule_pack' },
    { prop: 'publishStatus', label: '发布状态', type: 'dict', dict: 'gd_kb_pub_status' }
  ],
  columns: [
    { prop: 'id', label: 'ID', minWidth: 56 },
    { prop: 'docCode', label: '编号', minWidth: 138 },
    { prop: 'title', label: '文档 / 专题标题', link: true, minWidth: 230, showOverflowTooltip: true },
    { prop: 'categoryName', label: '分类', sortable: false, minWidth: 92 },
    { prop: 'rulePack', label: '口径', dict: 'gd_kb_rule_pack', minWidth: 98 },
    { prop: 'chunkCount', label: '切片', minWidth: 66, formatter: r => (r.chunkCount || 0) + ' 块' },
    { prop: 'isBanner', label: 'Banner', minWidth: 68, formatter: r => r.isBanner ? '是' : '-' },
    { prop: 'isFeatured', label: '精选', minWidth: 60, formatter: r => r.isFeatured ? '是' : '-' },
    { prop: 'viewCount', label: '浏览', minWidth: 66 },
    { prop: 'likeCount', label: '赞', minWidth: 56 },
    { prop: 'publishStatus', label: '状态', dict: 'gd_kb_pub_status', minWidth: 80 }
  ],
  form: [
    { prop: 'title', label: '文档标题', required: true, span: 16, maxlength: 160 },
    { prop: 'categoryId', label: '分类', type: 'select', options: () => cats, required: true, span: 8 },
    { prop: 'docCode', label: '文件编号', maxlength: 60, placeholder: '如 GB-GP-2026-003' },
    { prop: 'authorOrg', label: '发布机构', maxlength: 120 },
    { prop: 'rulePack', label: '规则口径', type: 'dict', dict: 'gd_kb_rule_pack' },
    { prop: 'version', label: '版本号', maxlength: 30, placeholder: '如 V2026.09' },
    { prop: 'tags', label: '关键词标签', span: 16, placeholder: '逗号分隔，如 逢人配,同花顺,迟到判罚' },
    { prop: 'sort', label: '排序', type: 'number', min: 0, span: 8 },
    { prop: 'isBanner', label: '宣传Banner', type: 'radio', options: [{ label: '否', value: 0 }, { label: '是', value: 1 }] },
    { prop: 'isFeatured', label: '精选专栏', type: 'radio', options: [{ label: '否', value: 0 }, { label: '是', value: 1 }] },
    { prop: 'publishStatus', label: '发布状态', type: 'radio', dict: 'gd_kb_pub_status' },
    { prop: 'cover', label: '封面图', type: 'image' },
    { prop: 'summary', label: '摘要', type: 'textarea', rows: 2, span: 24, maxlength: 500 },
    { prop: 'contentMd', label: '全文正文', type: 'textarea', rows: 14, span: 24, placeholder: '支持 Markdown / 纯文本，保存后点击「切片索引」即可同步 AI 知识助手' }
  ],
  defaults: { rulePack: 'COMMON', version: 'V2026.1', publishStatus: 1, isBanner: 0, isFeatured: 0, sort: 20 },
  actions: [
    { label: '预览', click: openPreview },
    { label: '切片索引', perm: 'gd:kbDoc:edit', click: doReindex }
  ]
}
</script>

<style scoped>
.doc-meta { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; font-size: 12.5px; color: var(--gd-text-2); margin-bottom: 12px; }
.doc-body { max-height: 62vh; overflow: auto; white-space: pre-wrap; line-height: 1.75; font-size: 13.5px; background: var(--el-fill-color-light); padding: 14px 18px; border-radius: 10px; }
</style>
