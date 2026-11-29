<template>
  <ProCrudPage
    title="认证课程"
    api-url="/biz/courses"
    detail-url="/biz/courses/:id"
    export-url="/biz/courses/export"
    export-name="官方认证培训课程表"
    search-placeholder="课程名称 / 讲师 / 基地"
    help-text="发布官方认证掼蛋培训课程（入门筑基、进阶实训、裁判认证、大师讲堂），学员可在移动端H5一键报名。"
    :perms="{ add: 'course:add', edit: 'course:edit', delete: 'course:delete', export: 'course:export' }"
    :filters="[{
      prop: 'category', label: '课程分类', type: 'select',
      options: [
        { label: '入门筑基', value: '入门筑基' },
        { label: '进阶实训', value: '进阶实训' },
        { label: '裁判认证', value: '裁判认证' },
        { label: '大师讲堂', value: '大师讲堂' }
      ]
    }]"
    :columns="columns"
    :form-fields="formFields"
  />
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import request from '@/utils/request'
import ProCrudPage, { ColumnDef, FormFieldDef } from '@/components/ProCrudPage.vue'

const columns: ColumnDef[] = [
  { prop: 'title', label: '认证课程名称', minWidth: 205, clickable: true },
  { prop: 'category', label: '分类', width: 92, align: 'center' },
  { prop: 'instructor', label: '认证讲师', minWidth: 135 },
  { prop: 'baseName', label: '授课基地', minWidth: 155 },
  { prop: 'scheduleTime', label: '开课时间', width: 148, sortable: true },
  { prop: 'lessonHours', label: '课时', width: 70, sortable: true, align: 'center', formatter: (r) => `${r.lessonHours}节` },
  { prop: 'currentStudents', label: '报名进度', width: 88, sortable: true, align: 'center', formatter: (r) => `${r.currentStudents}/${r.maxStudents}` },
  {
    prop: 'status', label: '状态', width: 82, sortable: true, align: 'center',
    tagMap: { 1: { label: '招生中', type: 'success' }, 2: { label: '授课中', type: 'warning' }, 3: { label: '已结课', type: 'info' } }
  },
  { prop: 'createTime', label: '提交时间', width: 148, sortable: true }
]

const formFields = ref<FormFieldDef[]>([
  { prop: 'title', label: '课程名称', required: true, full: true },
  {
    prop: 'category', label: '课程分类', type: 'select', required: true, defaultValue: '进阶实训',
    options: [
      { label: '入门筑基', value: '入门筑基' },
      { label: '进阶实训', value: '进阶实训' },
      { label: '裁判认证', value: '裁判认证' },
      { label: '大师讲堂', value: '大师讲堂' }
    ]
  },
  { prop: 'instructor', label: '认证讲师', required: true },
  { prop: 'baseId', label: '授课基地', type: 'select', required: true, options: [] },
  { prop: 'scheduleTime', label: '开课时间', type: 'datetime', required: true },
  { prop: 'lessonHours', label: '总课时数', type: 'number', min: 1, max: 100, defaultValue: 8 },
  { prop: 'maxStudents', label: '招生上限', type: 'number', min: 5, max: 300, defaultValue: 40 },
  { prop: 'status', label: '课程状态', type: 'select', defaultValue: 1, options: [{ label: '招生中', value: 1 }, { label: '授课中', value: 2 }, { label: '已结课', value: 3 }] },
  { prop: 'summary', label: '课程大纲与认证说明', type: 'textarea', full: true }
])

onMounted(async () => {
  const res: any = await request.get('/biz/bases/options')
  const f = formFields.value.find((i) => i.prop === 'baseId')
  if (f) f.options = (res.data || []).map((b: any) => ({ label: b.baseName, value: b.id }))
})
</script>
