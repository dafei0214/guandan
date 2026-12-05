<template>
  <CrudPage ref="crud" :config="config">
    <template #summary>
      <div class="kpi-inline" v-if="rec.data">
        <span class="kp">实收 <b class="g">¥{{ fmtM(rec.data.totalPaid) }}</b>（{{ rec.data.paidCount }}笔）</span>
        <span class="kp">消费实收 <b>¥{{ fmtM(rec.data.consumerPaid) }}</b></span>
        <span class="kp">退款 <b class="r">¥{{ fmtM(rec.data.totalRefund) }}</b>（{{ rec.data.refundCount }}笔）</span>
        <span class="kp">净入账 <b class="p">¥{{ fmtM(rec.data.netAmount) }}</b></span>
        <span v-if="rec.data.pendingRefundCount > 0" class="kp warn">待审退款 <b>{{ rec.data.pendingRefundCount }}</b></span>
      </div>
    </template>
    <template #dialogs>
      <el-dialog v-model="rec.visible" title="统一支付对账汇总（7 类业务 · 渠道拆分）" width="900px" :close-on-click-modal="false" draggable>
        <div class="rec-bar">
          <el-date-picker v-model="rec.range" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" size="small" style="width:260px" @change="loadRec" />
          <el-button size="small" type="primary" @click="loadRec">刷新对账</el-button>
          <span class="rec-gw">{{ rec.data?.gatewayMode }}</span>
        </div>
        <div v-if="rec.data" class="rec-cards">
          <div class="rc"><span>总实收金额</span><b class="g">¥{{ fmtM(rec.data.totalPaid) }}</b><small>{{ rec.data.paidCount }} 笔</small></div>
          <div class="rc"><span>消费实收(不含充值)</span><b>¥{{ fmtM(rec.data.consumerPaid) }}</b><small>计入推广基数</small></div>
          <div class="rc"><span>总退款金额</span><b class="r">¥{{ fmtM(rec.data.totalRefund) }}</b><small>{{ rec.data.refundCount }} 笔</small></div>
          <div class="rc"><span>净入账金额</span><b class="p">¥{{ fmtM(rec.data.netAmount) }}</b><small>券抵扣 ¥{{ fmtM(rec.data.totalDiscount) }}</small></div>
        </div>
        <div class="rec-sec">按业务类型拆分</div>
        <el-table v-loading="rec.loading" :data="rec.data?.byBiz || []" border size="small" style="margin-bottom:14px">
          <el-table-column prop="name" label="业务类型" min-width="110" />
          <el-table-column prop="paidCount" label="收款笔数" width="90" align="right" />
          <el-table-column label="实收金额" min-width="110" align="right"><template #default="{ row }">¥{{ fmtM(row.paidAmount) }}</template></el-table-column>
          <el-table-column prop="refundCount" label="退款笔数" width="90" align="right" />
          <el-table-column label="退款金额" min-width="110" align="right"><template #default="{ row }">¥{{ fmtM(row.refundAmount) }}</template></el-table-column>
          <el-table-column label="净入账" min-width="110" align="right"><template #default="{ row }"><b>¥{{ fmtM(row.netAmount) }}</b></template></el-table-column>
          <el-table-column label="计入推广" width="96" align="center">
            <template #default="{ row }"><el-tag :type="row.promoEligible ? 'success' : 'info'" size="small">{{ row.promoEligible ? '计入' : '不计(防重)' }}</el-tag></template>
          </el-table-column>
        </el-table>
        <div class="rec-sec">按支付渠道拆分</div>
        <el-table :data="rec.data?.byChannel || []" border size="small">
          <el-table-column prop="name" label="支付渠道" min-width="120" />
          <el-table-column prop="paidCount" label="收款笔数" width="100" align="right" />
          <el-table-column label="实收金额" min-width="120" align="right"><template #default="{ row }">¥{{ fmtM(row.paidAmount) }}</template></el-table-column>
          <el-table-column prop="refundCount" label="退款笔数" width="100" align="right" />
          <el-table-column label="退款金额" min-width="120" align="right"><template #default="{ row }">¥{{ fmtM(row.refundAmount) }}</template></el-table-column>
          <el-table-column label="净入账" min-width="120" align="right"><template #default="{ row }"><b>¥{{ fmtM(row.netAmount) }}</b></template></el-table-column>
        </el-table>
      </el-dialog>
    </template>
  </CrudPage>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { get, post } from '@/api/request'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const rec = reactive({ visible: false, loading: false, range: null, data: null })
const fmtM = v => Number(v || 0).toFixed(2)

async function loadRec() {
  rec.loading = true
  try {
    const params = rec.range?.length === 2 ? { startDate: rec.range[0], endDate: rec.range[1] } : {}
    rec.data = (await get('/admin/gd/paymentOrder/reconcile', params)).data
  } finally { rec.loading = false }
}
onMounted(loadRec)

const config = {
  title: '支付与退款流水',
  api: '/admin/gd/paymentOrder',
  perm: 'gd:paymentOrder',
  nameField: 'orderNo',
  noAdd: true,
  noEdit: true,
  noDelete: true,
  help: '统一归集 7 类业务（赛事报名/商家商品/会员开卡/陪打预约/供应商城/牌桌台费/储值充值）的支付与退款流水，并驱动推广掼豆计算与退款自动冲回。储值充值本身不计入推广奖励（消费余额时计入）。',
  search: [
    { prop: 'orderNo', label: '订单号' },
    { prop: 'bizType', label: '业务类型', type: 'dict', dict: 'gd_pay_biz_type' },
    { prop: 'payChannel', label: '支付渠道', type: 'dict', dict: 'gd_pay_channel' },
    { prop: 'payStatus', label: '支付状态', type: 'dict', dict: 'gd_order_pay_status' },
    { prop: 'memberId', label: '会员', type: 'member' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 },
    { prop: 'orderNo', label: '订单号', link: true, minWidth: 165 },
    { prop: 'bizType', label: '业务类型', dict: 'gd_pay_biz_type', minWidth: 92 },
    { prop: 'bizTitle', label: '业务名称', minWidth: 180 },
    { prop: 'memberName', label: '会员昵称', sortable: false, minWidth: 100 },
    { prop: 'payChannel', label: '渠道', dict: 'gd_pay_channel', minWidth: 88 },
    { prop: 'feeAmount', label: '应付', type: 'money', minWidth: 78 },
    { prop: 'discountAmount', label: '券抵扣', type: 'money', minWidth: 76 },
    { prop: 'payAmount', label: '实付', type: 'money', minWidth: 82 },
    { prop: 'payStatus', label: '状态', dict: 'gd_order_pay_status', minWidth: 94 },
    { prop: 'payTime', label: '支付时间', minWidth: 152 }
  ],
  toolbar: [
    { label: '对账明细', icon: 'DataAnalysis', perm: 'gd:paymentOrder:list', click: () => { rec.visible = true; loadRec() } }
  ],
  actions: [
    {
      label: '确认收款',
      type: 'success',
      perm: 'gd:paymentOrder:edit',
      show: r => r.payStatus === 0,
      click: async (r, ctx) => {
        await ElMessageBox.confirm(`确认将订单【${r.orderNo}】标记为已收款并生效吗？`, '确认收款', { closeOnClickModal: false })
        const res = await post(`/admin/gd/paymentOrder/${r.orderNo}/confirm`)
        ElMessage.success(res.msg || '操作成功')
        ctx.load(); loadRec()
      }
    },
    {
      label: '同意退款',
      type: 'warning',
      perm: 'gd:paymentOrder:refund',
      show: r => r.bizType === 1 && (r.payStatus === 2 || r.payStatus === 1),
      click: async (r, ctx) => {
        const { value } = await ElMessageBox.prompt(`同意退款 ¥${r.payAmount} 并原路模拟退回（自动退回优惠券、释放名额并冲回关联推广掼豆）？`, '退款审核', {
          inputPlaceholder: '审核备注（选填）',
          closeOnClickModal: false
        })
        const res = await post(`/admin/gd/paymentOrder/${r.id}/refund`, { approve: true, remark: value || '审核通过' })
        ElMessage.success(res.msg || '已退款')
        ctx.load(); loadRec()
      }
    },
    {
      label: '驳回退款',
      type: 'danger',
      perm: 'gd:paymentOrder:refund',
      show: r => r.bizType === 1 && r.payStatus === 2,
      click: async (r, ctx) => {
        const { value } = await ElMessageBox.prompt('请输入驳回退款的原因', '驳回退款', { closeOnClickModal: false })
        const res = await post(`/admin/gd/paymentOrder/${r.id}/refund`, { approve: false, remark: value || '不符合退费条件' })
        ElMessage.success(res.msg || '已驳回')
        ctx.load(); loadRec()
      }
    }
  ]
}
</script>
<style scoped>
.kpi-inline { display: flex; align-items: center; gap: 12px; font-size: 12px; color: var(--gd-text-2); margin-right: 8px; }
.kp b { font-size: 13px; font-variant-numeric: tabular-nums; }
.g { color: #34c759; } .r { color: #e8453c; } .p { color: #007aff; }
.kp.warn { color: #ff9500; }
.rec-bar { display: flex; align-items: center; gap: 10px; margin-bottom: 12px; }
.rec-gw { margin-left: auto; font-size: 12px; color: var(--gd-text-2); }
.rec-cards { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; margin-bottom: 14px; }
.rc { padding: 12px 14px; border-radius: 10px; background: var(--el-fill-color-light); display: flex; flex-direction: column; gap: 2px; }
.rc span { font-size: 12px; color: var(--gd-text-2); }
.rc b { font-size: 20px; font-variant-numeric: tabular-nums; }
.rc small { font-size: 11px; color: var(--gd-text-2); }
.rec-sec { font-size: 13px; font-weight: 600; margin-bottom: 6px; }
</style>
