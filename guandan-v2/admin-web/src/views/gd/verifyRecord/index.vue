<template>
  <CrudPage ref="crud" :config="config">
    <template #dialogs="{ ctx }">
      <el-dialog v-model="scan.visible" title="扫码核销" width="620px" :close-on-click-modal="false" draggable @closed="resetScan">
        <el-form label-width="90px" @submit.prevent>
          <el-form-item v-if="!ownerBase" label="核销基地" required>
            <RemoteSelect v-model="scan.baseId" kind="base" placeholder="选择核销所在基地" />
          </el-form-item>
          <el-form-item label="核销码" required>
            <div style="display:flex;gap:8px;width:100%">
              <el-input v-model="scan.code" placeholder="扫码枪扫描或输入会员出示的核销码（GDVERIFY:…）" clearable @keyup.enter="lookup" />
              <el-button type="primary" :loading="scan.loading" @click="lookup">查询</el-button>
            </div>
          </el-form-item>
        </el-form>
        <template v-if="scan.info">
          <el-alert :closable="false" type="success" style="margin-bottom:10px"
                    :title="`会员：${scan.info.member.nickname}（${scan.info.member.phone}）· 基地：${scan.info.baseName}`" />
          <div v-if="scan.info.bookings?.length" class="bks">
            <div class="bt">今日预约（勾选后一并完成到店签到）</div>
            <el-checkbox v-for="b in scan.info.bookings" :key="b.id" :model-value="scan.bookingId === b.id" @change="v => (scan.bookingId = v ? b.id : null)">
              {{ b.tableName }} · {{ b.slot }}（{{ b.bookingNo }}）
            </el-checkbox>
          </div>
          <el-table :data="items" border size="small" highlight-current-row @current-change="r => (scan.pick = r)" max-height="260">
            <el-table-column width="44" align="center"><template #default="{ row }"><el-radio :model-value="scan.pick?.key" :value="row.key" @click.prevent="scan.pick = row" /></template></el-table-column>
            <el-table-column prop="kind" label="类型" width="80" />
            <el-table-column prop="name" label="名称" min-width="180" show-overflow-tooltip />
            <el-table-column prop="remain" label="剩余" width="80" />
            <el-table-column prop="expire" label="到期" min-width="150" />
          </el-table>
          <el-empty v-if="!items.length" :image-size="60" description="该会员在本基地暂无可用会员卡/免费券" />
          <el-button v-if="scan.bookingId && scan.pick && items.length" link type="primary" style="margin-top:6px" @click="scan.pick = null">不扣次，仅签到</el-button>
          <el-form v-if="scan.pick" label-width="90px" style="margin-top:12px" @submit.prevent>
            <el-form-item v-if="scan.pick.type === 'card'" label="扣减次数">
              <el-input-number v-model="scan.times" :min="1" :max="scan.pick.remain" />
            </el-form-item>
            <el-form-item label="备注"><el-input v-model="scan.remark" placeholder="选填，例如：包间 A3 两人" maxlength="100" /></el-form-item>
          </el-form>
        </template>
        <template #footer>
          <el-button @click="scan.visible = false">取消</el-button>
          <el-button type="primary" :disabled="!scan.pick && !scan.bookingId" :loading="scan.submitting" @click="submit(ctx)">确认核销</el-button>
        </template>
      </el-dialog>
    </template>
  </CrudPage>
</template>

<style scoped>
.bks { background: var(--el-fill-color-light); border-radius: 8px; padding: 8px 12px; margin-bottom: 10px; }
.bt { font-size: 12px; color: var(--gd-text-2); margin-bottom: 4px; }
</style>

<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import RemoteSelect from '@/components/RemoteSelect.vue'
import { post } from '@/api/request'
import { useUserStore } from '@/store/user'

const crud = ref()
const ownerBase = computed(() => useUserStore().user?.baseId)
const scan = reactive({ visible: false, baseId: null, code: '', info: null, pick: null, bookingId: null, times: 1, remark: '', loading: false, submitting: false })
const items = computed(() => {
  const i = scan.info
  if (!i) return []
  return [
    ...(i.cards || []).map(c => ({ key: 'c' + c.id, type: 'card', id: c.id, kind: '会员卡', name: `${c.cardName}（${c.cardNo}）`, remain: c.remainTimes, expire: c.expireTime })),
    ...(i.coupons || []).map(c => ({ key: 'q' + c.id, type: 'coupon', id: c.id, kind: '免费券', name: c.couponName, remain: 1, expire: c.expireTime }))
  ]
})
function resetScan() { Object.assign(scan, { code: '', info: null, pick: null, bookingId: null, times: 1, remark: '' }) }
async function lookup() {
  if (!scan.code.trim()) return ElMessage.warning('请输入核销码')
  if (!ownerBase.value && !scan.baseId) return ElMessage.warning('请选择核销基地')
  scan.loading = true
  try { const r = await post('/admin/gd/verifyRecord/lookup', { code: scan.code.trim(), baseId: scan.baseId }); scan.info = r.data; scan.pick = items.value[0] || null; scan.bookingId = r.data.bookings?.[0]?.id || null }
  finally { scan.loading = false }
}
async function submit(ctx) {
  const p = scan.pick
  scan.submitting = true
  try {
    const r = await post('/admin/gd/verifyRecord/scan', { code: scan.code.trim(), baseId: scan.baseId, times: scan.times, remark: scan.remark,
      memberCardId: p?.type === 'card' ? p.id : null, couponId: p?.type === 'coupon' ? p.id : null, bookingId: scan.bookingId })
    ElMessage.success(r.msg); scan.visible = false; ctx.load()
  } finally { scan.submitting = false }
}

const config = {
  title: '核销记录', api: '/admin/gd/verifyRecord', perm: 'gd:verifyRecord', noAdd: true, noEdit: true, noDelete: true,
  help: '记录基地老板扫码核销、后台扣次的每一次扣减，可按基地、会员、方式筛选并导出对账。误核销可“撤销”，次数或免费券将退回会员。基地馆长仅能看到本基地数据。',
  toolbar: [{ label: '扫码核销', icon: 'Camera', type: 'primary', plain: false, perm: 'gd:verifyRecord:scan', click: () => (scan.visible = true) }],
  search: [
    { prop: 'memberId', label: '会员', type: 'member' }, { prop: 'baseId', label: '基地', type: 'base' },
    { prop: 'verifyType', label: '核销类型', type: 'dict', dict: 'gd_verify_type' }, { prop: 'verifyWay', label: '核销方式', type: 'dict', dict: 'gd_verify_way' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'gd_verify_status' },
    { prop: 'operatorName', label: '操作人' }, { prop: 'createTime', label: '核销时间', type: 'daterange' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'memberName', label: '会员', sortable: false }, { prop: 'itemName', label: '卡/券', sortable: false, minWidth: 200 },
    { prop: 'baseName', label: '基地', sortable: false, minWidth: 150 }, { prop: 'verifyType', label: '核销类型', dict: 'gd_verify_type' },
    { prop: 'verifyWay', label: '核销方式', dict: 'gd_verify_way' }, { prop: 'times', label: '扣减次数', minWidth: 90 },
    { prop: 'status', label: '状态', dict: 'gd_verify_status', minWidth: 80 },
    { prop: 'operatorName', label: '操作人', minWidth: 160 }, { prop: 'createTime', label: '核销时间', minWidth: 160 }
  ],
  detail: [
    { prop: 'id', label: 'ID' }, { prop: 'memberName', label: '会员' }, { prop: 'itemName', label: '卡/券' }, { prop: 'baseName', label: '基地' },
    { prop: 'verifyType', label: '核销类型', dict: 'gd_verify_type' }, { prop: 'verifyWay', label: '核销方式', dict: 'gd_verify_way' },
    { prop: 'times', label: '扣减次数' }, { prop: 'status', label: '状态', dict: 'gd_verify_status' }, { prop: 'operatorName', label: '操作人' }, { prop: 'createTime', label: '核销时间' },
    { prop: 'revokeBy', label: '撤销人' }, { prop: 'revokeTime', label: '撤销时间' }, { prop: 'revokeReason', label: '撤销原因', long: true }, { prop: 'remark', label: '备注', long: true }
  ],
  actions: [
    { label: '撤销', type: 'danger', perm: 'gd:verifyRecord:revoke', show: r => r.status !== 1, click: async (r, c) => {
      const { value } = await ElMessageBox.prompt(`撤销【${r.memberName}】的这次核销（${r.times} 次），次数/免费券将退回会员。请输入撤销原因：`, '撤销核销', {
        inputPattern: /\S+/, inputErrorMessage: '请填写撤销原因', confirmButtonText: '确认撤销', type: 'warning', closeOnClickModal: false })
      const res = await c.put(`/admin/gd/verifyRecord/revoke/${r.id}?reason=${encodeURIComponent(value)}`)
      ElMessage.success(res.msg); c.load() } }
  ]
}
</script>
