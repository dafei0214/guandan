<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const audit = (pass) => async (r, c) => {
  let remark = '审核通过'
  if (pass) await ElMessageBox.confirm(`确认通过商品【${r.name}】？通过后商家可上架销售。`, '审核通过', { type: 'success', closeOnClickModal: false })
  else remark = (await ElMessageBox.prompt('请填写驳回原因（将通知商家）', '驳回商品', { inputPattern: /\S+/, inputErrorMessage: '请填写原因', closeOnClickModal: false })).value
  const res = await c.put('/admin/gd/merchantGoods/audit/' + r.id, { pass, remark }); ElMessage.success(res.msg); c.load()
}
const config = {
  title: '商品管理', api: '/admin/gd/merchantGoods', perm: 'gd:merchantGoods', nameField: 'name',
  help: '第三方商家和基地自营（原“到店引流套餐”）的商品统一在这里管理。商家在 H5 工作台新增或修改商品后进入“审核中”，审核通过才会在“周边商家”商城展示。后台新增的商品默认已通过。商品名称和说明会经过内容合规检测。',
  search: [{ prop: 'name', label: '商品名称' }, { prop: 'merchantId', label: '商家', type: 'merchant' }, { prop: 'category', label: '分类', type: 'dict', dict: 'gd_item_category' }, { prop: 'auditStatus', label: '审核状态', type: 'dict', dict: 'gd_audit_status' }, { prop: 'status', label: '上架', type: 'dict', dict: 'sys_normal_disable' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'name', label: '商品名称', link: true, minWidth: 180 }, { prop: 'merchantName', label: '商家', sortable: false, minWidth: 150 }, { prop: 'category', label: '分类', dict: 'gd_item_category', minWidth: 90 },
    { prop: 'price', label: '售价', minWidth: 80, formatter: r => '¥' + r.price }, { prop: 'stock', label: '库存', minWidth: 70 }, { prop: 'soldCount', label: '已售', minWidth: 70 },
    { prop: 'auditStatus', label: '审核', dict: 'gd_audit_status', minWidth: 90 }, { prop: 'status', label: '上架', dict: 'sys_normal_disable', minWidth: 80 }, { prop: 'updateTime', label: '更新时间', minWidth: 160 }
  ],
  form: [
    { prop: 'merchantId', label: '商家', type: 'merchant', required: true }, { prop: 'name', label: '商品名称', required: true }, { prop: 'category', label: '商品分类', type: 'dict', dict: 'gd_item_category' },
    { prop: 'price', label: '售价(元)', type: 'number', min: 0.01, precision: 2, required: true }, { prop: 'originPrice', label: '原价(元)', type: 'number', min: 0, precision: 2 },
    { prop: 'stock', label: '库存', type: 'number', min: 0 }, { prop: 'validDays', label: '有效天数', type: 'number', min: 1, max: 365, help: '购买后多少天内到店核销，过期自动失效' },
    { prop: 'sort', label: '排序', type: 'number' }, { prop: 'status', label: '上架状态', type: 'radio', dict: 'sys_normal_disable' },
    { prop: 'cover', label: '封面', type: 'image' }, { prop: 'description', label: '商品说明', type: 'textarea' }
  ],
  defaults: { category: 1, stock: 100, validDays: 30, sort: 0, status: 0 },
  actions: [
    { label: '通过', perm: 'gd:merchantGoods:audit', type: 'success', show: r => r.auditStatus === 0, click: audit(true) },
    { label: '驳回', perm: 'gd:merchantGoods:audit', type: 'danger', show: r => r.auditStatus === 0, click: audit(false) }
  ]
}
</script>
