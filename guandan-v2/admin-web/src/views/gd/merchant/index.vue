<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const audit = (pass) => async (r, c) => {
  let remark = '资料齐全，审核通过'
  if (pass) await ElMessageBox.confirm(`确认通过【${r.name}】的入驻申请？`, '审核通过', { type: 'success', closeOnClickModal: false })
  else remark = (await ElMessageBox.prompt('请填写驳回原因（将通知申请人）', '驳回入驻', { inputPattern: /\S+/, inputErrorMessage: '请填写原因', closeOnClickModal: false })).value
  const res = await c.put('/admin/gd/merchant/audit/' + r.id, { pass, remark }); ElMessage.success(res.msg); c.load()
}
const config = {
  title: '入驻商家', api: '/admin/gd/merchant', perm: 'gd:merchant', nameField: 'name',
  help: '茶饮、牌具、餐饮等周边商家在 H5“我的 → 商家工作台”提交入驻，审核通过后可上架商品（商品需再次审核）。会员购买后到店出示 8 位核销码，商家在工作台核销。\n每月 1 日“商家月度结算”任务按上月已核销订单生成结算单，扣除平台服务费（抽成比例默认取“参数配置 → 商家”，可按商家单独修改）。',
  search: [{ prop: 'name', label: '商家名称' }, { prop: 'merchantType', label: '商家类型', type: 'dict', dict: 'gd_merchant_type' }, { prop: 'category', label: '类目', type: 'dict', dict: 'gd_merchant_category' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_merchant_status' }, { prop: 'city', label: '城市' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'name', label: '商家名称', link: true, minWidth: 170 }, { prop: 'merchantType', label: '类型', dict: 'gd_merchant_type', minWidth: 90 }, { prop: 'category', label: '类目', dict: 'gd_merchant_category', minWidth: 80 },
    { prop: 'ownerName', label: '负责人', sortable: false }, { prop: 'phone', label: '电话', minWidth: 120 }, { prop: 'city', label: '城市', minWidth: 70 },
    { prop: 'commissionRate', label: '抽成', minWidth: 70, formatter: r => (r.commissionRate ?? '-') + '%' }, { prop: 'goodsCount', label: '在售商品', sortable: false, minWidth: 90 },
    { prop: 'status', label: '状态', dict: 'gd_merchant_status', minWidth: 90 }, { prop: 'createTime', label: '申请时间', minWidth: 160 }
  ],
  form: [
    { prop: 'name', label: '商家名称', required: true }, { prop: 'merchantType', label: '商家类型', type: 'radio', dict: 'gd_merchant_type', help: '基地自营：基地自己卖的到店套餐，通常不抽成' }, { prop: 'category', label: '类目', type: 'dict', dict: 'gd_merchant_category', required: true },
    { prop: 'ownerId', label: '负责人会员', type: 'member', required: true, help: '该会员在 H5 中进入商家工作台' }, { prop: 'baseId', label: '合作基地', type: 'base' },
    { prop: 'contact', label: '联系人', required: true }, { prop: 'phone', label: '联系电话', required: true }, { prop: 'city', label: '城市' }, { prop: 'address', label: '地址' },
    { prop: 'commissionRate', label: '平台抽成(%)', type: 'number', min: 0, max: 100, precision: 1 }, { prop: 'settleAccount', label: '结算账户' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'gd_merchant_status' }, { prop: 'logo', label: 'Logo', type: 'image' }, { prop: 'intro', label: '商家介绍', type: 'textarea' }
  ],
  defaults: { merchantType: 1, category: 1, commissionRate: 10, status: 1 },
  detail: [
    { prop: 'name', label: '商家名称' }, { prop: 'merchantType', label: '类型', dict: 'gd_merchant_type' }, { prop: 'category', label: '类目', dict: 'gd_merchant_category' }, { prop: 'ownerName', label: '负责人' }, { prop: 'baseName', label: '合作基地' },
    { prop: 'contact', label: '联系人' }, { prop: 'phone', label: '电话' }, { prop: 'city', label: '城市' }, { prop: 'address', label: '地址' },
    { prop: 'commissionRate', label: '平台抽成(%)' }, { prop: 'settleAccount', label: '结算账户' }, { prop: 'status', label: '状态', dict: 'gd_merchant_status' },
    { prop: 'auditTime', label: '审核时间' }, { prop: 'auditRemark', label: '审核意见', long: true }, { prop: 'licenseImg', label: '营业执照', type: 'image' }, { prop: 'intro', label: '介绍', long: true }
  ],
  actions: [
    { label: '通过', perm: 'gd:merchant:audit', type: 'success', show: r => r.status === 0, click: audit(true) },
    { label: '驳回', perm: 'gd:merchant:audit', type: 'danger', show: r => r.status === 0, click: audit(false) }
  ]
}
</script>
