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
  title: '会员优惠券', api: '/admin/gd/memberCoupon', perm: 'gd:memberCoupon', noAdd: true, nameField: 'couponCode',
  search: [
    { prop: 'couponCode', label: '券码' }, { prop: 'memberId', label: '会员', type: 'member' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_coupon_status' },
    { prop: 'source', label: '来源', type: 'dict', dict: 'gd_coupon_source' }, { prop: 'couponName', label: '券名称' }, { prop: 'createTime', label: '领取时间', type: 'daterange' }
  ],
  columns: [
    { prop: 'couponCode', label: '券码', link: true, minWidth: 120 }, { prop: 'couponName', label: '券名称', minWidth: 140 }, { prop: 'memberName', label: '会员', sortable: false },
    { prop: 'source', label: '来源', dict: 'gd_coupon_source' }, { prop: 'status', label: '状态', dict: 'gd_coupon_status', minWidth: 80 }, { prop: 'baseName', label: '适用基地', sortable: false, minWidth: 140 },
    { prop: 'expireTime', label: '到期时间', minWidth: 160 }, { prop: 'useTime', label: '使用时间', minWidth: 160 }, { prop: 'createTime', label: '领取时间', minWidth: 160 }
  ],
  form: [{ prop: 'expireTime', label: '到期时间', type: 'datetime' }, { prop: 'status', label: '状态', type: 'radio', dict: 'gd_coupon_status' }],
  actions: [{ label: '核销', perm: 'gd:memberCoupon:verify', show: r => r.status === 0, click: async (r, c) => {
    await ElMessageBox.confirm(`确认核销【${r.memberName}】的“${r.couponName}”？`, '后台核销', { type: 'warning', closeOnClickModal: false })
    const res = await c.put('/admin/gd/memberCoupon/verify/' + r.id); ElMessage.success(res.msg); c.load() } }]
}
</script>
