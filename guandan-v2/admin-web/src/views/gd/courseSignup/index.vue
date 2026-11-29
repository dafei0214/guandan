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
  title: '课程报名', api: '/admin/gd/courseSignup', perm: 'gd:courseSignup', importable: true,
  search: [{ prop: 'courseId', label: '课程', type: 'course' }, { prop: 'memberId', label: '会员', type: 'member' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_course_signup_status' }, { prop: 'createTime', label: '报名时间', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'courseName', label: '课程', sortable: false, minWidth: 200 }, { prop: 'memberName', label: '会员', sortable: false },
    { prop: 'phone', label: '电话' }, { prop: 'status', label: '状态', dict: 'gd_course_signup_status' }, { prop: 'createTime', label: '报名时间', minWidth: 160 }
  ],
  form: [
    { prop: 'courseId', label: '课程', type: 'course', required: true, lockOnEdit: true }, { prop: 'memberId', label: '会员', type: 'member', required: true, lockOnEdit: true },
    { prop: 'phone', label: '电话' }, { prop: 'status', label: '状态', type: 'radio', dict: 'gd_course_signup_status', help: '标记为“已结业”表示完成课程并获得认证' }
  ],
  defaults: { status: 0 }
}
</script>
