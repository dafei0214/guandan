<template>
  <CrudPage :config="config" />
</template>

<script setup>
import CrudPage from '@/components/CrudPage.vue'

const config = {
  title: '知识切片', api: '/admin/gd/kbChunk', perm: 'gd:kbChunk', nameField: 'title', formWidth: '820px',
  help: 'MySQL 8 ngram 全文检索与 AI 问答 RAG 的最小溯源单元。可在「权威知识库」中一键自动切片，也可在此手工微调单个条款与关键词权重。',
  search: [
    { prop: 'title', label: '切片标题' },
    { prop: 'content', label: '正文包含' },
    { prop: 'rulePack', label: '口径', type: 'dict', dict: 'gd_kb_rule_pack' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }
  ],
  columns: [
    { prop: 'id', label: 'ID', minWidth: 58 },
    { prop: 'docTitle', label: '所属文档', sortable: false, minWidth: 180, showOverflowTooltip: true },
    { prop: 'chapter', label: '章节', minWidth: 120, showOverflowTooltip: true },
    { prop: 'clauseNo', label: '条款号', minWidth: 92 },
    { prop: 'title', label: '切片标题', link: true, minWidth: 180, showOverflowTooltip: true },
    { prop: 'rulePack', label: '口径', dict: 'gd_kb_rule_pack', minWidth: 92 },
    { prop: 'keywords', label: '关键词', minWidth: 160, showOverflowTooltip: true },
    { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 74 }
  ],
  form: [
    { prop: 'docId', label: '所属文档ID', type: 'number', min: 1, required: true },
    { prop: 'rulePack', label: '规则口径', type: 'dict', dict: 'gd_kb_rule_pack' },
    { prop: 'chapter', label: '章节名', maxlength: 100 },
    { prop: 'clauseNo', label: '条款号', maxlength: 50, placeholder: '如 第十一条' },
    { prop: 'title', label: '切片标题', span: 24, maxlength: 140 },
    { prop: 'keywords', label: '检索关键词', span: 24, maxlength: 300, placeholder: '逗号分隔' },
    { prop: 'content', label: '切片正文', type: 'textarea', rows: 8, span: 24, required: true },
    { prop: 'sort', label: '排序', type: 'number', min: 0 },
    { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' }
  ],
  defaults: { rulePack: 'COMMON', sort: 0, status: 0 }
}
</script>
