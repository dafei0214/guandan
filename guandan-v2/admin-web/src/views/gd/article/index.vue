<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const config = {
  title: '掼蛋学堂', api: '/admin/gd/article', perm: 'gd:article', nameField: 'title', formWidth: '960px',
  help: '规则入门、技巧进阶、赛事解读、裁判知识等图文内容，展示在 H5“掼蛋学堂”。\n正文为纯文本：以“## ”开头的行显示为小标题，以“- ”开头的行显示为列表，空行分段。\n可关联认证课程：文章底部展示课程报名入口，课程详情页展示配套文章。会员读完文章可完成“阅读学堂文章”掼豆任务。内容提交时会做合规敏感词检查。',
  search: [{ prop: 'title', label: '标题' }, { prop: 'category', label: '分类', type: 'dict', dict: 'gd_article_category' }, { prop: 'courseId', label: '关联课程', type: 'course' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_article_status' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'title', label: '标题', link: true, minWidth: 240 },
    { prop: 'category', label: '分类', dict: 'gd_article_category', minWidth: 90 }, { prop: 'courseName', label: '关联课程', sortable: false, minWidth: 180 },
    { prop: 'author', label: '作者' }, { prop: 'viewCount', label: '阅读数', minWidth: 80 }, { prop: 'recommend', label: '推荐', dict: 'sys_yes_no', minWidth: 70 },
    { prop: 'sort', label: '排序', minWidth: 70 }, { prop: 'status', label: '状态', dict: 'gd_article_status', minWidth: 80 }, { prop: 'createTime', label: '发布时间', minWidth: 160 }
  ],
  form: [
    { prop: 'title', label: '标题', required: true, span: 24 }, { prop: 'category', label: '分类', type: 'dict', dict: 'gd_article_category', required: true },
    { prop: 'author', label: '作者' }, { prop: 'courseId', label: '关联课程', type: 'course', help: '选填，读者可从文章直达课程报名' },
    { prop: 'recommend', label: '推荐', type: 'radio', dict: 'sys_yes_no' }, { prop: 'sort', label: '排序', type: 'number' },
    { prop: 'status', label: '状态', type: 'radio', dict: 'gd_article_status' }, { prop: 'cover', label: '封面', type: 'image' },
    { prop: 'summary', label: '摘要', type: 'textarea', rows: 2, maxlength: 300 },
    { prop: 'content', label: '正文', type: 'textarea', rows: 14, maxlength: 20000, required: true, placeholder: '## 小标题\n- 列表项\n普通段落' }
  ],
  detail: [
    { prop: 'title', label: '标题', long: true }, { prop: 'category', label: '分类', dict: 'gd_article_category' }, { prop: 'courseName', label: '关联课程' },
    { prop: 'author', label: '作者' }, { prop: 'viewCount', label: '阅读数' }, { prop: 'summary', label: '摘要', long: true },
    { prop: 'content', label: '正文', type: 'code', long: true }, { prop: 'createTime', label: '发布时间' }
  ],
  defaults: { category: 1, recommend: 0, sort: 0, status: 0 }
}
</script>
