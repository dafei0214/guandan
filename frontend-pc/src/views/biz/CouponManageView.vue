<template>
  <ProCrudPage
    title="优惠券"
    api-url="/biz/coupons"
    export-url="/biz/coupons/export"
    export-name="免费体验券发放台账"
    search-placeholder="券码 / 券名称 / 持有人"
    help-text="管理邀请好友获赠及运营定向发放的「基地免费体验券」，支持一键发券、核销状态维护与Excel导出。"
    add-text="定向发券"
    :perms="{ add: 'marketing:coupon:add', edit: 'marketing:coupon:edit', delete: 'marketing:coupon:delete', export: 'marketing:coupon:export' }"
    :filters="[{
      prop: 'status', label: '券状态', type: 'select',
      options: [{ label: '未使用', value: 0 }, { label: '已核销', value: 1 }, { label: '已过期', value: 2 }]
    }]"
    :columns="columns"
    :form-fields="formFields"
  />
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import request from '@/utils/request'
import ProCrudPage, { ColumnDef, FormFieldDef } from '@/components/ProCrudPage.vue'

const columns: ColumnDef[] = [
  { prop: 'couponCode', label: '体验券码', minWidth: 145, clickable: true },
  { prop: 'couponName', label: '券名称', minWidth: 165, clickable: true },
  { prop: 'userNickname', label: '持有人', width: 112 },
  { prop: 'applicableBase', label: '适用基地', minWidth: 160 },
  {
    prop: 'status', label: '状态', width: 84, sortable: true, align: 'center',
    tagMap: { 0: { label: '未使用', type: 'success' }, 1: { label: '已核销', type: 'info' }, 2: { label: '已过期', type: 'danger' } }
  },
  { prop: 'expireTime', label: '过期时间', width: 148, sortable: true },
  { prop: 'createTime', label: '发放时间', width: 148, sortable: true }
]

const formFields = ref<FormFieldDef[]>([
  { prop: 'userId', label: '发放对象', type: 'select', required: true, options: [], disableOnEdit: true },
  { prop: 'couponName', label: '体验券名称', required: true, defaultValue: '官方合作基地免费体验券' },
  { prop: 'applicableBase', label: '适用范围', defaultValue: '全国官方合作基地通用' },
  { prop: 'status', label: '使用状态', type: 'select', defaultValue: 0, options: [{ label: '未使用', value: 0 }, { label: '已核销', value: 1 }, { label: '已过期', value: 2 }] },
  { prop: 'expireTime', label: '到期时间', type: 'datetime' },
  { prop: 'sourceDesc', label: '发券来源说明', full: true, defaultValue: '平台运营活动定向赠送' }
])

onMounted(async () => {
  const res: any = await request.get('/sys/users', { params: { pageNum: 1, pageSize: 60 } })
  const f = formFields.value.find((i) => i.prop === 'userId')
  if (f) f.options = (res.data?.records || []).map((u: any) => ({ label: `${u.nickname} (${u.username})`, value: u.id }))
})
</script>
