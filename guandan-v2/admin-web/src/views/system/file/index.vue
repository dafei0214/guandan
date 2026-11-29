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
  title: '文件', api: '/admin/system/file', perm: 'system:file', noAdd: true, noEdit: true, nameField: 'originalName',
  help: '所有上传文件存储于 MinIO（或本地存储），删除记录会同时删除存储对象。',
  search: [{ prop: 'originalName', label: '文件名' }, { prop: 'bizType', label: '业务类型' }, { prop: 'storage', label: '存储方式', type: 'select', options: [{ label: 'MinIO', value: 'minio' }, { label: '本地', value: 'local' }] }, { prop: 'uploader', label: '上传人' }, { prop: 'createTime', label: '上传时间', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'url', label: '预览', type: 'image', minWidth: 70 }, { prop: 'originalName', label: '文件名', link: true, minWidth: 200 },
    { prop: 'objectName', label: '存储对象', minWidth: 240 }, { prop: 'fileSize', label: '大小', formatter: r => (r.fileSize / 1024).toFixed(1) + ' KB' }, { prop: 'contentType', label: '类型' },
    { prop: 'storage', label: '存储' , minWidth: 70}, { prop: 'uploader', label: '上传人' }, { prop: 'createTime', label: '上传时间', minWidth: 160 }
  ],
  detail: [{ prop: 'originalName', label: '文件名' }, { prop: 'objectName', label: '存储对象' }, { prop: 'url', label: '访问地址' }, { prop: 'fileSize', label: '大小(字节)' }, { prop: 'contentType', label: '类型' }, { prop: 'storage', label: '存储方式' }, { prop: 'uploader', label: '上传人' }, { prop: 'createTime', label: '上传时间' }, { prop: 'url', label: '预览', type: 'image' }]
}
</script>
