<template>
  <CrudPage :config="config" />
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const config = {
  title: '陪打预约', api: '/admin/gd/coachBooking', perm: 'gd:coachBooking', noAdd: true, noEdit: true, noDelete: true, nameField: 'bookingNo',
  help: '会员在 H5 预约陪打并支付后进入“待确认”，陪打师在工作台确认或拒绝（拒绝自动全额退款）。开始前仍未确认的预约由定时任务自动取消退款；已确认的预约结束 24 小时后自动完成。\n会员在陪打师确认后、开始前若干小时内不能自行取消（见“参数配置 → 陪打”），可由平台在这里取消并全额退款。',
  search: [{ prop: 'bookingNo', label: '预约单号' }, { prop: 'memberId', label: '会员', type: 'member' }, { prop: 'coachId', label: '陪打师ID', type: 'number' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'gd_coach_booking_status' }, { prop: 'bookDate', label: '预约日期', type: 'daterange' }],
  columns: [
    { prop: 'bookingNo', label: '预约单号', link: true, minWidth: 180 }, { prop: 'memberName', label: '会员', sortable: false, minWidth: 100 }, { prop: 'coachName', label: '陪打师', sortable: false, minWidth: 130 },
    { prop: 'level', label: '等级', dict: 'gd_coach_level', minWidth: 80 }, { prop: 'bookDate', label: '日期', type: 'date', minWidth: 110 },
    { prop: 'startTime', label: '时段', minWidth: 110, formatter: r => `${r.startTime} · ${r.hours}小时` }, { prop: 'area', label: '区域', minWidth: 100 },
    { prop: 'amount', label: '金额', minWidth: 80, formatter: r => '¥' + r.amount }, { prop: 'payChannel', label: '支付', dict: 'gd_pay_channel', minWidth: 90 },
    { prop: 'status', label: '状态', dict: 'gd_coach_booking_status', minWidth: 90 }, { prop: 'rating', label: '评分', minWidth: 70 }, { prop: 'createTime', label: '下单时间', minWidth: 160 }
  ],
  detail: [
    { prop: 'bookingNo', label: '预约单号' }, { prop: 'status', label: '状态', dict: 'gd_coach_booking_status' }, { prop: 'memberName', label: '会员' }, { prop: 'contactPhone', label: '联系电话' },
    { prop: 'coachName', label: '陪打师' }, { prop: 'level', label: '等级', dict: 'gd_coach_level' }, { prop: 'bookDate', label: '日期', type: 'date' }, { prop: 'startTime', label: '开始', formatter: r => `${r.startTime}（${r.hours} 小时）` },
    { prop: 'area', label: '区域' }, { prop: 'address', label: '地点' }, { prop: 'unitPrice', label: '单价(元/小时)' }, { prop: 'amount', label: '金额' },
    { prop: 'commissionAmount', label: '平台服务费' }, { prop: 'payChannel', label: '支付方式', dict: 'gd_pay_channel' }, { prop: 'payTime', label: '支付时间' }, { prop: 'transactionNo', label: '交易流水' },
    { prop: 'remark', label: '备注', long: true }, { prop: 'cancelReason', label: '取消/拒绝原因', long: true }, { prop: 'finishTime', label: '完成时间' },
    { prop: 'rating', label: '评分' }, { prop: 'review', label: '评价', long: true }
  ],
  actions: [
    { label: '取消退款', perm: 'gd:coachBooking:cancel', type: 'danger', show: r => [0, 1, 2].includes(r.status), click: async (r, c) => {
      const { value } = await ElMessageBox.prompt(`取消 ${r.memberName} 预约 ${r.coachName} 的陪打（${r.bookDate} ${r.startTime}），已付 ¥${r.amount} 将全额退回。请填写原因：`, '取消预约', { inputPattern: /\S+/, inputErrorMessage: '请填写原因', closeOnClickModal: false })
      const res = await c.put('/admin/gd/coachBooking/cancel/' + r.id, { reason: value }); ElMessage.success(res.msg); c.load()
    } }
  ]
}
</script>
