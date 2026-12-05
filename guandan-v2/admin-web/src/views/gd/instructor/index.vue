<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const config = {
  title: '讲师与裁判IP',
  api: '/admin/gd/instructor',
  perm: 'gd:instructor',
  nameField: 'name',
  help: '官方认证讲师、裁判员及双证导师 IP 档案库。已核验导师将在 H5 端展示官方认证蓝标、认证编号，并与认证课程自动关联导流。',
  search: [
    { prop: 'name', label: '姓名' },
    { prop: 'roleType', label: '导师身份', type: 'dict', dict: 'gd_instructor_role' },
    { prop: 'certLevel', label: '认证级别', type: 'dict', dict: 'gd_cert_level' },
    { prop: 'certNo', label: '认证编号' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 },
    { prop: 'avatar', label: '形象照', type: 'image', minWidth: 70 },
    { prop: 'name', label: '姓名', link: true, minWidth: 100 },
    { prop: 'roleType', label: '身份', dict: 'gd_instructor_role', minWidth: 96 },
    { prop: 'title', label: '头衔称号', minWidth: 175 },
    { prop: 'certLevel', label: '级别', dict: 'gd_cert_level', minWidth: 80 },
    { prop: 'certNo', label: '认证编号', minWidth: 165 },
    { prop: 'verified', label: '蓝标核验', dict: 'sys_yes_no', minWidth: 84 },
    { prop: 'courseCount', label: '授课', minWidth: 66, align: 'center' },
    { prop: 'eventCount', label: '执裁', minWidth: 66, align: 'center' },
    { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 76 }
  ],
  form: [
    { prop: 'name', label: '姓名', required: true },
    { prop: 'roleType', label: '导师身份', type: 'radio', dict: 'gd_instructor_role', required: true },
    { prop: 'title', label: '头衔称号', required: true },
    { prop: 'certNo', label: '官方认证编号', required: true },
    { prop: 'certLevel', label: '认证级别', type: 'radio', dict: 'gd_cert_level', required: true },
    { prop: 'verified', label: '平台蓝标核验', type: 'radio', dict: 'sys_yes_no' },
    { prop: 'orgId', label: '所属组织', type: 'org' },
    { prop: 'specialty', label: '擅长领域' },
    { prop: 'courseCount', label: '累计授课数', type: 'number', min: 0 },
    { prop: 'eventCount', label: '累计执裁场次', type: 'number', min: 0 },
    { prop: 'sort', label: '排序', type: 'number' },
    { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' },
    { prop: 'avatar', label: '形象照', type: 'image' },
    { prop: 'bio', label: '履历与荣誉简介', type: 'textarea' }
  ],
  defaults: { roleType: 1, certLevel: 2, verified: 1, courseCount: 0, eventCount: 0, sort: 0, status: 0 }
}
</script>
