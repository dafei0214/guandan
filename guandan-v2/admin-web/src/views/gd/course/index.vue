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
  title: '认证课程', api: '/admin/gd/course', perm: 'gd:course', importable: true, nameField: 'name',
  search: [{ prop: 'name', label: '课程名称' }, { prop: 'courseType', label: '课程类型', type: 'dict', dict: 'gd_course_type' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_course_status' }, { prop: 'teacher', label: '讲师' }, { prop: 'startTime', label: '开课日期', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'cover', label: '封面', type: 'image', minWidth: 70 }, { prop: 'name', label: '课程名称', link: true, minWidth: 200 },
    { prop: 'courseType', label: '类型', dict: 'gd_course_type', minWidth: 90 }, { prop: 'teacher', label: '讲师' }, { prop: 'baseName', label: '上课基地', sortable: false, minWidth: 160 },
    { prop: 'startTime', label: '开课时间', minWidth: 160 }, { prop: 'signupCount', label: '报名', formatter: r => `${r.signupCount}/${r.capacity}`, minWidth: 70 },
    { prop: 'status', label: '状态', dict: 'gd_course_status', minWidth: 80 }, { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'name', label: '课程名称', required: true, span: 24 }, { prop: 'courseType', label: '课程类型', type: 'dict', dict: 'gd_course_type', required: true },
    { prop: 'teacher', label: '讲师', required: true }, { prop: 'instructorId', label: '关联讲师IP', type: 'instructor', help: '关联后在 H5 课程详情可点击直达讲师认证主页' }, { prop: 'baseId', label: '上课基地', type: 'base' }, { prop: 'startTime', label: '开课时间', type: 'datetime', required: true },
    { prop: 'hours', label: '课时', type: 'number', min: 1 }, { prop: 'capacity', label: '名额', type: 'number', min: 1 },
    { prop: 'certificate', label: '认证证书', help: '结业后颁发的证书名称，非认证课可留空' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_course_status' },
    { prop: 'cover', label: '封面', type: 'image' }, { prop: 'intro', label: '课程介绍', type: 'textarea' }
  ],
  defaults: { courseType: 1, hours: 2, capacity: 30, status: 0 }
}
</script>
