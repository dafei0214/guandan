<template>
  <CrudPage ref="crud" :config="config">
    <template #summary>
      <div class="rules">
        <span>规则：</span>
        <span>爽约（发起人标记未到场）<b class="r">-{{ rules.noShow }}</b></span>
        <span>开局前 {{ rules.lateQuitHours }} 小时内退出 <b class="r">-{{ rules.lateQuit }}</b></span>
        <span>按时完成满员约局 <b class="g">+{{ rules.complete }}</b>（上限 100）</span>
        <span>低于 <b>{{ rules.minCreate }}</b> 分不能发起，低于 <b>{{ rules.minJoin }}</b> 分不能报名</span>
        <span>扣分后 {{ rules.appealDays }} 天内可申诉</span>
      </div>
    </template>
  </CrudPage>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { get } from '@/api/request'

const crud = ref()
const rules = ref({})
onMounted(async () => { try { rules.value = (await get('/admin/gd/creditLog/rules')).data } catch { /* ignore */ } })

async function handle(r, c, pass) {
  const { value } = await ElMessageBox.prompt(`会员【${r.memberName}】申诉理由：${r.appealReason || '-'}\n请填写处理意见：`, pass ? '通过申诉（退回扣分）' : '驳回申诉', {
    inputValue: pass ? '核实属实，予以退回' : '', inputPattern: /\S+/, inputErrorMessage: '请填写处理意见', type: pass ? 'success' : 'warning', closeOnClickModal: false })
  const res = await c.put('/admin/gd/creditLog/handle/' + r.id, { pass, remark: value })
  ElMessage.success(res.msg); c.load()
}

const config = {
  title: '信用记录', api: '/admin/gd/creditLog', perm: 'gd:creditLog', addText: '调整信用分', noEdit: true,
  help: '约局信用体系：初始 100 分。发起人可在开局后标记成员“未到场”，开局前临时退出也会扣分；按时完成满员约局逐步恢复。会员可在 H5“我的 → 信用分”中申诉，在此处理。分值和阈值可在“参数配置 → 信用”中调整。',
  search: [
    { prop: 'memberId', label: '会员', type: 'member' }, { prop: 'creditType', label: '类型', type: 'dict', dict: 'gd_credit_type' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'gd_credit_status' }, { prop: 'createTime', label: '记录时间', type: 'daterange' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'memberName', label: '会员', sortable: false },
    { prop: 'creditType', label: '类型', dict: 'gd_credit_type', minWidth: 100 },
    { prop: 'changeScore', label: '变动', minWidth: 70, formatter: r => (r.changeScore > 0 ? '+' : '') + r.changeScore },
    { prop: 'afterScore', label: '变动后', minWidth: 80 }, { prop: 'reason', label: '原因', minWidth: 260 },
    { prop: 'status', label: '状态', dict: 'gd_credit_status', minWidth: 90 }, { prop: 'appealReason', label: '申诉理由', minWidth: 180 },
    { prop: 'createTime', label: '记录时间', minWidth: 160 }
  ],
  form: [
    { prop: 'memberId', label: '会员', type: 'member', required: true, span: 24 },
    { prop: 'changeScore', label: '调整分值', type: 'number', required: true, min: -100, max: 100, help: '正数加分、负数扣分，结果限制在 0-100' },
    { prop: 'reason', label: '调整原因', type: 'textarea', required: true }
  ],
  detail: [
    { prop: 'id', label: 'ID' }, { prop: 'memberName', label: '会员' }, { prop: 'creditType', label: '类型', dict: 'gd_credit_type' },
    { prop: 'changeScore', label: '变动分值' }, { prop: 'afterScore', label: '变动后' }, { prop: 'matchTitle', label: '关联约局' },
    { prop: 'reporterName', label: '记录人' }, { prop: 'status', label: '状态', dict: 'gd_credit_status' }, { prop: 'reason', label: '原因', long: true },
    { prop: 'appealReason', label: '申诉理由', long: true }, { prop: 'appealTime', label: '申诉时间' }, { prop: 'handleBy', label: '处理人' },
    { prop: 'handleTime', label: '处理时间' }, { prop: 'handleRemark', label: '处理意见' }, { prop: 'createTime', label: '记录时间' }
  ],
  actions: [
    { label: '通过', perm: 'gd:creditLog:handle', type: 'success', show: r => r.status === 1, click: (r, c) => handle(r, c, true) },
    { label: '驳回', perm: 'gd:creditLog:handle', type: 'danger', show: r => r.status === 1, click: (r, c) => handle(r, c, false) }
  ]
}
</script>

<style scoped>
.rules { display: flex; flex-wrap: wrap; gap: 6px 16px; font-size: 12px; color: var(--gd-text-2); background: var(--el-fill-color-light); border-radius: 8px; padding: 6px 12px; margin-bottom: 10px; }
.rules b { color: var(--el-text-color-primary); } .rules .r { color: #ff3b30; } .rules .g { color: #34c759; }
</style>
