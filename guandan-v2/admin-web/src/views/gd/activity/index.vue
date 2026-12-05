<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const isGroup = f => f.activityType === 1
const isCoupon = f => f.activityType === 2 || f.activityType === 3
const isLike = f => f.activityType === 3
const config = {
  title: '营销活动', api: '/admin/gd/activity', perm: 'gd:activity', nameField: 'name',
  help: '拼团开卡：选择会员卡类型、成团人数与拼团价，会员发起后在时限内凑满人数即成团并自动发卡，未成团自动全额退款（模拟支付原路退回）。\n限时领券：在活动时间内按“每人限领”领取指定优惠券，库存取优惠券模板的发放总量。\n集赞解锁：会员发起后分享给好友点赞，集满“目标赞数”自动发放所选优惠券，集赞明细见“集赞记录”。\n活动数据可在“裂变数据”页查看。会员卡、优惠券仅限场地使用，不可提现。',
  search: [{ prop: 'name', label: '活动名称' }, { prop: 'activityType', label: '活动类型', type: 'dict', dict: 'gd_activity_type' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'name', label: '活动名称', link: true, minWidth: 180 },
    { prop: 'activityType', label: '类型', dict: 'gd_activity_type', minWidth: 90 },
    { prop: 'groupPrice', label: '内容', sortable: false, minWidth: 200, formatter: r => (r.activityType === 1 ? `${r.cardName || '-'} · ${r.groupSize}人团 ¥${r.groupPrice}（原价 ¥${r.originPrice ?? '-'}）` : r.activityType === 3 ? `${r.couponName || '-'} · 集 ${r.likeTarget} 赞 · 每人 ${r.perLimit} 次` : `${r.couponName || '-'} · 每人限领 ${r.perLimit}`) },
    { prop: 'phase', label: '进度', sortable: false, minWidth: 80, formatter: r => ['未开始', '进行中', '已结束'][r.phase] ?? '-' },
    { prop: 'joinedCount', label: '参与人次', minWidth: 90 }, { prop: 'startTime', label: '开始时间', minWidth: 160 }, { prop: 'endTime', label: '结束时间', minWidth: 160 },
    { prop: 'sort', label: '排序', minWidth: 70 }, { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 80 }
  ],
  form: [
    { prop: 'name', label: '活动名称', required: true }, { prop: 'activityType', label: '活动类型', type: 'radio', dict: 'gd_activity_type', required: true },
    { prop: 'cardTypeId', label: '会员卡类型', type: 'cardType', show: isGroup, required: true },
    { prop: 'groupSize', label: '成团人数', type: 'number', min: 2, max: 10, show: isGroup },
    { prop: 'groupPrice', label: '拼团价(元)', type: 'number', min: 0.01, precision: 2, show: isGroup, help: '须低于会员卡原价' },
    { prop: 'groupHours', label: '成团时限(小时)', type: 'number', min: 1, max: 168, show: isGroup, help: '发起后超过时限未凑满即自动退款' },
    { prop: 'couponTemplateId', label: '优惠券模板', type: 'couponTemplate', show: isCoupon },
    { prop: 'likeTarget', label: '目标赞数', type: 'number', min: 2, max: 100, show: isLike, required: true },
    { prop: 'perLimit', label: '每人限领', type: 'number', min: 1, max: 10, show: isCoupon, help: '集赞活动为每人可发起次数' },
    { prop: 'startTime', label: '开始时间', type: 'datetime', required: true }, { prop: 'endTime', label: '结束时间', type: 'datetime', required: true },
    { prop: 'sort', label: '排序', type: 'number' }, { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' },
    { prop: 'cover', label: '封面', type: 'image' },
    { prop: 'description', label: '活动说明', type: 'textarea' }
  ],
  defaults: { activityType: 1, groupSize: 3, groupHours: 24, perLimit: 1, likeTarget: 10, sort: 0, status: 0 }
}
</script>
