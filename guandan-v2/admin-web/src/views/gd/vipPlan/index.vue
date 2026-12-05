<template>
  <CrudPage :config="config" />
</template>
<script setup>
import CrudPage from '@/components/CrudPage.vue'
const config = {
  title: '五档平台会员', api: '/admin/gd/vipPlan', perm: 'gd:vipPlan', nameField: 'planName',
  help: 'BP 表 5 五档平台年费会员（体验0 / 轻享199 / 掼友365 / 尊享980 / 黑金1980）。与 211/985 场馆卡叠加购买时，折扣不重复计算，系统自动取最优一项执行。',
  search: [
    { prop: 'planCode', label: '编码' },
    { prop: 'planName', label: '名称' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }
  ],
  columns: [
    { prop: 'planCode', label: '编码', minWidth: 78 },
    { prop: 'planName', label: '档位名称', link: true, minWidth: 96 },
    { prop: 'annualPrice', label: '年费', type: 'money', minWidth: 88 },
    { prop: 'eventDiscount', label: '赛事折扣', minWidth: 86, formatter: r => r.freeEventFlag === 1 || r.eventDiscount === 0 ? '免报名' : (r.eventDiscount === 100 ? '无折' : `${r.eventDiscount / 10}折`) },
    { prop: 'roomDiscount', label: '包间折扣', minWidth: 86, formatter: r => r.roomDiscount === 100 ? '无折' : `${r.roomDiscount / 10}折` },
    { prop: 'shopDiscount', label: '商城折扣', minWidth: 86, formatter: r => r.shopDiscount === 100 ? '无折' : `${r.shopDiscount / 10}折` },
    { prop: 'monthlyVouchers', label: '月体验券', minWidth: 78 },
    { prop: 'coachLessons', label: '赠私教课', minWidth: 78 },
    { prop: 'beanRenewMonthly', label: '豆续费/月', minWidth: 90, formatter: r => r.beanRenewMonthly > 0 ? `${r.beanRenewMonthly}豆` : '-' },
    { prop: 'fitCrowd', label: '适配人群', minWidth: 140, showOverflowTooltip: true },
    { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 74 }
  ],
  form: [
    { prop: 'planCode', label: '档位编码', required: true },
    { prop: 'planName', label: '档位名称', required: true },
    { prop: 'tierLevel', label: '档位序号', type: 'number', min: 0 },
    { prop: 'annualPrice', label: '年费(元)', type: 'number', precision: 2, min: 0, required: true },
    { prop: 'validDays', label: '有效天数(0长期)', type: 'number', min: 0 },
    { prop: 'eventDiscount', label: '赛事折扣(0-100)', type: 'number', min: 0, max: 100 },
    { prop: 'roomDiscount', label: '包间折扣(0-100)', type: 'number', min: 0, max: 100 },
    { prop: 'shopDiscount', label: '商城折扣(0-100)', type: 'number', min: 0, max: 100 },
    { prop: 'monthlyVouchers', label: '每月体验券', type: 'number', min: 0 },
    { prop: 'coachLessons', label: '赠送教练课', type: 'number', min: 0 },
    { prop: 'beanRenewMonthly', label: '掼豆月续费数', type: 'number', min: 0 },
    { prop: 'badgeColor', label: '卡面色', type: 'color' },
    { prop: 'fitCrowd', label: '适配人群' },
    { prop: 'benefitsText', label: '核心权益说明', type: 'textarea', rows: 3 },
    { prop: 'sort', label: '排序', type: 'number' },
    { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' }
  ],
  defaults: { validDays: 365, eventDiscount: 100, roomDiscount: 100, shopDiscount: 100, status: 0, sort: 0 }
}
</script>
