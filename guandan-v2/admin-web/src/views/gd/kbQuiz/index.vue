<template>
  <CrudPage :config="config" />
</template>

<script setup>
import { reactive } from 'vue'
import CrudPage from '@/components/CrudPage.vue'
import { get } from '@/api/request'

const cats = reactive([])
get('/admin/gd/kbCategory/list').then(r => {
  const rows = Array.isArray(r.data) ? r.data : (r.data?.rows || [])
  cats.push(...rows.map(c => ({ label: c.name, value: c.id })))
})

const config = {
  title: '科普题库', api: '/admin/gd/kbQuiz', perm: 'gd:kbQuiz', nameField: 'question', formWidth: '820px',
  help: '用于 H5 知识库「每日一题」闯关答题与考级理论预热；会员每日答对前 N 题（参数 gd.kb.quizDailyLimit，默认 3 题）自动发放不可提现掼豆奖励。',
  search: [
    { prop: 'question', label: '题干' },
    { prop: 'categoryId', label: '分类', type: 'select', options: () => cats },
    { prop: 'difficulty', label: '难度', type: 'dict', dict: 'gd_kb_difficulty' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }
  ],
  columns: [
    { prop: 'id', label: 'ID', minWidth: 56 },
    { prop: 'question', label: '题干', link: true, minWidth: 260, showOverflowTooltip: true },
    { prop: 'categoryName', label: '分类', sortable: false, minWidth: 92 },
    { prop: 'clauseNo', label: '出处条款', minWidth: 96 },
    { prop: 'answer', label: '答案', minWidth: 62 },
    { prop: 'difficulty', label: '难度', dict: 'gd_kb_difficulty', minWidth: 80 },
    { prop: 'beanReward', label: '奖豆', minWidth: 68, formatter: r => `+${r.beanReward || 5}` },
    { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 74 }
  ],
  form: [
    { prop: 'categoryId', label: '分类', type: 'select', options: () => cats, required: true },
    { prop: 'difficulty', label: '难度', type: 'dict', dict: 'gd_kb_difficulty', required: true },
    { prop: 'docId', label: '关联文档ID', type: 'number', min: 1 },
    { prop: 'clauseNo', label: '出处条款', maxlength: 50 },
    { prop: 'question', label: '题干', type: 'textarea', rows: 2, span: 24, required: true, maxlength: 400 },
    { prop: 'optionA', label: '选项 A', span: 12, required: true, maxlength: 200 },
    { prop: 'optionB', label: '选项 B', span: 12, required: true, maxlength: 200 },
    { prop: 'optionC', label: '选项 C', span: 12, required: true, maxlength: 200 },
    { prop: 'optionD', label: '选项 D', span: 12, required: true, maxlength: 200 },
    { prop: 'answer', label: '正确答案', type: 'radio', required: true, options: [{ label: 'A', value: 'A' }, { label: 'B', value: 'B' }, { label: 'C', value: 'C' }, { label: 'D', value: 'D' }] },
    { prop: 'beanReward', label: '答对奖豆', type: 'number', min: 0, max: 100 },
    { prop: 'explanation', label: '答案解析', type: 'textarea', rows: 3, span: 24, maxlength: 500 },
    { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' }
  ],
  defaults: { difficulty: 1, answer: 'A', beanReward: 5, status: 0 }
}
</script>
