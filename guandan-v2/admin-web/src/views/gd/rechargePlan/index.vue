<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const config = {
  title: '充值套餐', api: '/admin/gd/rechargePlan', perm: 'gd:rechargePlan', nameField: 'name',
  help: '会员在 H5“我的钱包”选择套餐充值（演示环境为模拟支付），充值金额 + 赠送金额一并计入余额。余额可用于开通会员卡、购买周边商家商品、支付牌桌台费。\n自定义金额充值不享赠送，最低/最高金额与储值总开关在“参数配置 → 储值”中设置。',
  search: [{ prop: 'name', label: '套餐名称' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'name', label: '套餐名称', link: true, minWidth: 150 },
    { prop: 'payAmount', label: '充值金额', minWidth: 100, formatter: r => '¥' + r.payAmount }, { prop: 'giftAmount', label: '赠送金额', minWidth: 100, formatter: r => '¥' + (r.giftAmount ?? 0) },
    { prop: 'description', label: '说明', minWidth: 200 }, { prop: 'sort', label: '排序', minWidth: 70 }, { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 80 },
    { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'name', label: '套餐名称', required: true }, { prop: 'payAmount', label: '充值金额(元)', type: 'number', min: 1, precision: 2, required: true },
    { prop: 'giftAmount', label: '赠送金额(元)', type: 'number', min: 0, precision: 2, help: '赠送部分不可单独退款，退充值时一并扣回' },
    { prop: 'sort', label: '排序', type: 'number' }, { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' },
    { prop: 'description', label: '说明', type: 'textarea' }
  ],
  defaults: { giftAmount: 0, sort: 0, status: 0 }
}
</script>
