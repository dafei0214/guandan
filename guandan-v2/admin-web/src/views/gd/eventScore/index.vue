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
  title: '成绩积分', api: '/admin/gd/eventScore', perm: 'gd:eventScore', importable: true, addText: '录入成绩',
  help: '录入后自动为会员增加积分并写入积分流水；修改积分按差值调整；删除成绩会回退积分。支持 Excel 批量导入（填写赛事ID、会员ID、名次、积分）。',
  search: [{ prop: 'eventId', label: '赛事', type: 'event' }, { prop: 'memberId', label: '会员', type: 'member' }, { prop: 'ranking', label: '名次', type: 'number' }, { prop: 'createTime', label: '录入时间', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'eventName', label: '赛事', sortable: false, minWidth: 200 }, { prop: 'memberName', label: '会员', sortable: false },
    { prop: 'ranking', label: '名次', minWidth: 70 }, { prop: 'points', label: '获得积分' }, { prop: 'remark', label: '备注' }, { prop: 'createBy', label: '录入人' }, { prop: 'createTime', label: '录入时间', minWidth: 160 }
  ],
  form: [
    { prop: 'eventId', label: '赛事', type: 'event', required: true, lockOnEdit: true }, { prop: 'memberId', label: '会员', type: 'member', required: true, lockOnEdit: true },
    { prop: 'ranking', label: '名次', type: 'number', min: 1 }, { prop: 'points', label: '获得积分', type: 'number', min: -9999, required: true }, { prop: 'remark', label: '备注', type: 'textarea' }
  ]
}
</script>
