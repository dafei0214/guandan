<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { post } from '@/api/request'

const crud = ref()

async function approve(r) {
  await ElMessageBox.confirm(
    `确认通过【${r.memberName || '会员#' + r.memberId} / ${r.realName}（${r.idCardMask}）】的实名认证？首次实名将自动发放不可提现掼豆。`,
    '审核通过',
    { type: 'success' }
  )
  const res = await post(`/admin/gd/realAuth/${r.id}/audit`, { approve: true, remark: '人工核验通过' })
  ElMessage.success(res.msg || '已审核通过')
  crud.value?.load?.()
}

async function reject(r) {
  const { value } = await ElMessageBox.prompt('请输入驳回原因（将站内信通知会员）', '驳回实名申请', {
    confirmButtonText: '确认驳回',
    cancelButtonText: '取消',
    inputPlaceholder: '如：姓名与证件信息不符',
    inputValidator: v => (v && v.trim().length >= 2) || '请填写至少 2 个字的驳回理由'
  })
  const res = await post(`/admin/gd/realAuth/${r.id}/audit`, { approve: false, remark: value.trim() })
  ElMessage.success(res.msg || '已驳回')
  crud.value?.load?.()
}

const config = {
  title: '实名认证审核',
  api: '/admin/gd/realAuth',
  perm: 'gd:realAuth',
  noAdd: true,
  noEdit: true,
  noDelete: true,
  help: '只读防篡改台账：身份证号仅存 SHA-256 摘要与脱敏号，绝不落明文。已实名且未满 16 周岁会员将自动限制消费支付；首次实名原子防重发放 100 不可提现掼豆。',
  search: [
    { prop: 'realName', label: '真实姓名' },
    { prop: 'status', label: '审核状态', type: 'dict', dict: 'gd_real_auth_status' },
    { prop: 'minorLevel', label: '年龄分级', type: 'dict', dict: 'gd_minor_level' },
    { prop: 'authChannel', label: '核验渠道', type: 'select', options: [
      { label: '校验码自动(IDCARD_MOCK)', value: 'IDCARD_MOCK' },
      { label: '人工复核(MANUAL)', value: 'MANUAL' },
      { label: '人脸API(FACE_API)', value: 'FACE_API' }
    ] }
  ],
  columns: [
    { prop: 'id', label: 'ID', minWidth: 56 },
    { prop: 'memberName', label: '会员昵称', sortable: false, minWidth: 100 },
    { prop: 'memberPhone', label: '手机号', sortable: false, minWidth: 112 },
    { prop: 'realName', label: '真实姓名', minWidth: 88 },
    { prop: 'idCardMask', label: '脱敏身份证号', minWidth: 162 },
    { prop: 'birthDate', label: '出生日期', minWidth: 102 },
    { prop: 'ageAtSubmit', label: '周岁', minWidth: 58 },
    { prop: 'minorLevel', label: '年龄分级', dict: 'gd_minor_level', minWidth: 116 },
    { prop: 'authChannel', label: '渠道', minWidth: 112 },
    { prop: 'status', label: '状态', dict: 'gd_real_auth_status', minWidth: 84 },
    { prop: 'rewardBeans', label: '赠豆', minWidth: 66 },
    { prop: 'auditBy', label: '审核人', minWidth: 92 },
    { prop: 'auditRemark', label: '备注/驳回理由', minWidth: 180, showOverflowTooltip: true },
    { prop: 'createTime', label: '提交时间', minWidth: 152 }
  ],
  actions: [
    { label: '通过', type: 'success', perm: 'gd:realAuth:audit', show: r => r.status === 0, click: approve },
    { label: '驳回', type: 'danger', perm: 'gd:realAuth:audit', show: r => r.status === 0, click: reject }
  ]
}
</script>
