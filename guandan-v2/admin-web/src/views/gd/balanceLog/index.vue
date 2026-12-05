<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const config = {
  title: '余额流水', api: '/admin/gd/balanceLog', perm: 'gd:balanceLog', addText: '调整余额', noEdit: true, noDelete: true,
  help: '会员储值余额的每一笔变动：充值、赠送、开卡、购买商品、台费、退款、后台调整、拼团未成团退回等。\n“调整余额”用于客服补偿或更正，扣减后余额不能小于 0，全部操作记入操作日志。',
  search: [{ prop: 'memberId', label: '会员', type: 'member' }, { prop: 'bizType', label: '类型', type: 'dict', dict: 'gd_balance_type' }, { prop: 'bizNo', label: '业务单号' }, { prop: 'createTime', label: '时间', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'memberName', label: '会员', sortable: false },
    { prop: 'changeAmount', label: '变动', minWidth: 90, formatter: r => (r.changeAmount > 0 ? '+' : '') + r.changeAmount },
    { prop: 'afterAmount', label: '变动后余额', minWidth: 100 }, { prop: 'bizType', label: '类型', dict: 'gd_balance_type', minWidth: 90 },
    { prop: 'bizNo', label: '业务单号', minWidth: 170 }, { prop: 'remark', label: '说明', minWidth: 220 }, { prop: 'createBy', label: '操作人' }, { prop: 'createTime', label: '时间', minWidth: 160 }
  ],
  form: [
    { prop: 'memberId', label: '会员', type: 'member', required: true, span: 24 },
    { prop: 'changeAmount', label: '调整金额(元)', type: 'number', required: true, min: -100000, max: 100000, precision: 2, help: '正数增加、负数扣减' },
    { prop: 'remark', label: '调整原因', type: 'textarea', required: true }
  ]
}
</script>
