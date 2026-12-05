<template>
  <CrudPage ref="crud" :config="config">
    <template #dialogs="{ ctx }">
      <el-dialog v-model="bk.visible" title="代客预约牌桌" width="760px" :close-on-click-modal="false" draggable>
        <el-form label-width="80px" inline @submit.prevent>
          <el-form-item label="会员" required><RemoteSelect v-model="bk.memberId" kind="member" style="width:220px" /></el-form-item>
          <el-form-item v-if="!ownerBase" label="基地" required><RemoteSelect v-model="bk.baseId" kind="base" style="width:220px" @change="loadAvail" /></el-form-item>
          <el-form-item label="日期" required>
            <el-date-picker v-model="bk.date" type="date" value-format="YYYY-MM-DD" :clearable="false" :disabled-date="d => d < Date.now() - 864e5" style="width:150px" @change="loadAvail" />
          </el-form-item>
        </el-form>
        <div v-if="av" class="grid">
          <div class="row head"><span class="tn">牌桌 \ 时段</span><span v-for="s in av.slots" :key="s.slot" class="cell">{{ s.slot }}<i>剩 {{ s.free }}</i></span></div>
          <div v-for="t in av.tables" :key="t.id" class="row">
            <span class="tn">{{ t.tableName }}<i>{{ t.capacity }} 人</i></span>
            <span v-for="(c, i) in t.cells" :key="c.slot" class="cell"
                  :class="{ busy: !c.free, past: av.slots[i].past, on: bk.tableId === t.id && bk.slot === c.slot }"
                  @click="c.free && !av.slots[i].past && (bk.tableId = t.id, bk.slot = c.slot)">
              {{ !c.free ? '已预约' : av.slots[i].past ? '已过' : bk.tableId === t.id && bk.slot === c.slot ? '已选' : '可预约' }}
            </span>
          </div>
          <el-empty v-if="!av.tables.length" :image-size="60" description="该基地还没有可预约牌桌，请先在“牌桌管理”中添加" />
        </div>
        <el-empty v-else :image-size="60" description="请选择基地" />
        <el-input v-model="bk.remark" placeholder="备注（选填）" maxlength="100" style="margin-top:10px" />
        <template #footer>
          <el-button @click="bk.visible = false">取消</el-button>
          <el-button type="primary" :disabled="!bk.memberId || !bk.tableId" :loading="bk.saving" @click="save(ctx)">确认预约</el-button>
        </template>
      </el-dialog>
      <el-dialog v-model="fee.visible" title="台费结算" width="460px" :close-on-click-modal="false" draggable>
        <div v-if="fee.row" style="margin-bottom:12px;color:var(--gd-text-2)">{{ fee.row.memberName }} · {{ fee.row.baseName }} {{ fee.row.tableName }} · {{ fee.row.bookDate }} {{ fee.row.slot }}</div>
        <el-form label-width="90px" @submit.prevent>
          <el-form-item label="计费方式"><el-radio-group v-model="fee.mode"><el-radio :value="1">按小时</el-radio><el-radio :value="2">按局</el-radio></el-radio-group></el-form-item>
          <el-form-item :label="fee.mode === 2 ? '局数' : '小时数'"><el-input-number v-model="fee.qty" :min="0.5" :step="fee.mode === 2 ? 1 : 0.5" :precision="1" controls-position="right" /></el-form-item>
          <el-form-item label="结算方式">
            <el-radio-group v-model="fee.action"><el-radio :value="1">会员线上支付</el-radio><el-radio :value="3">线下已收</el-radio><el-radio :value="4">免收</el-radio></el-radio-group>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="fee.visible = false">取消</el-button>
          <el-button type="primary" :loading="fee.saving" @click="saveFee">确定</el-button>
        </template>
      </el-dialog>
    </template>
  </CrudPage>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import RemoteSelect from '@/components/RemoteSelect.vue'
import { get, post } from '@/api/request'
import { useUserStore } from '@/store/user'

const crud = ref()
const ownerBase = computed(() => useUserStore().user?.baseId)
const bk = reactive({ visible: false, memberId: null, baseId: null, date: dayjs().format('YYYY-MM-DD'), tableId: null, slot: null, remark: '', saving: false })
const av = ref(null)
const fee = reactive({ visible: false, row: null, ctx: null, mode: 1, qty: 3, action: 1, saving: false })
function openFee(r, c) {
  const m = /(\d+):(\d+)\D+(\d+):(\d+)/.exec(r.slot || '')
  Object.assign(fee, { visible: true, row: r, ctx: c, mode: r.feeMode || 1, qty: Number(r.feeQty) || (m ? Math.max(1, (m[3] * 60 + +m[4] - m[1] * 60 - +m[2]) / 60) : 3), action: 1 })
}
async function saveFee() {
  fee.saving = true
  try { const r = await fee.ctx.put('/admin/gd/tableBooking/fee/' + fee.row.id, { mode: fee.mode, qty: fee.qty, action: fee.action }); ElMessage.success(r.msg); fee.visible = false; fee.ctx.load() } finally { fee.saving = false }
}
function open() {
  Object.assign(bk, { visible: true, memberId: null, baseId: ownerBase.value || null, date: dayjs().format('YYYY-MM-DD'), tableId: null, slot: null, remark: '' })
  av.value = null
  if (bk.baseId) loadAvail()
}
async function loadAvail() {
  bk.tableId = null; bk.slot = null
  const baseId = ownerBase.value || bk.baseId
  if (!baseId) return
  av.value = (await get('/admin/gd/tableBooking/availability', { baseId, date: bk.date })).data
}
async function save(ctx) {
  bk.saving = true
  try {
    const r = await post('/admin/gd/tableBooking', { memberId: bk.memberId, baseId: ownerBase.value || bk.baseId, tableId: bk.tableId, bookDate: bk.date, slot: bk.slot, remark: bk.remark })
    ElMessage.success(r.msg); bk.visible = false; ctx.load()
  } finally { bk.saving = false }
}

const config = {
  title: '牌桌预约', api: '/admin/gd/tableBooking', perm: 'gd:tableBooking', noAdd: true, nameField: 'bookingNo',
  help: '会员在 H5 基地详情“预约牌桌”按时段订桌，约局满员后发起人可一键锁桌。到店时在“核销记录 → 扫码核销”或 H5 老板核销中扫会员核销码，即可一并完成签到（可同时扣次）。超时未到店自动置为“已过期”。\n台费：会员到店签到后点“台费结算”，按基地的台费方式（按小时取牌桌单价 / 按局取基地每局价）填写数量，可推送会员线上支付（余额或微信），或登记线下已收、免收。',
  toolbar: [{ label: '代客预约', icon: 'Plus', type: 'primary', plain: false, perm: 'gd:tableBooking:add', click: open }],
  search: [
    { prop: 'bookingNo', label: '预约单号' }, { prop: 'baseId', label: '基地', type: 'base' }, { prop: 'memberId', label: '会员', type: 'member' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'gd_booking_status' }, { prop: 'bookDate', label: '预约日期', type: 'daterange' }
  ],
  columns: [
    { prop: 'bookingNo', label: '预约单号', link: true, minWidth: 170 }, { prop: 'baseName', label: '基地', sortable: false, minWidth: 170 },
    { prop: 'tableName', label: '牌桌', sortable: false, minWidth: 110 }, { prop: 'bookDate', label: '日期', minWidth: 110 }, { prop: 'slot', label: '时段', minWidth: 110 },
    { prop: 'memberName', label: '会员', sortable: false }, { prop: 'matchTitle', label: '关联约局', sortable: false, minWidth: 140 },
    { prop: 'status', label: '状态', dict: 'gd_booking_status', minWidth: 80 }, { prop: 'checkinTime', label: '到店时间', minWidth: 160 },
    { prop: 'feeAmount', label: '台费', minWidth: 80, formatter: r => (r.feeStatus ? '¥' + r.feeAmount : '-') }, { prop: 'feeStatus', label: '台费状态', dict: 'gd_fee_status', minWidth: 90 }, { prop: 'createTime', label: '预约时间', minWidth: 160 }
  ],
  form: [{ prop: 'people', label: '人数', type: 'number', min: 1, max: 20 }, { prop: 'remark', label: '备注', type: 'textarea' }],
  detail: [
    { prop: 'bookingNo', label: '预约单号' }, { prop: 'baseName', label: '基地' }, { prop: 'tableName', label: '牌桌' }, { prop: 'bookDate', label: '日期' },
    { prop: 'slot', label: '时段' }, { prop: 'memberName', label: '会员' }, { prop: 'phone', label: '联系电话' }, { prop: 'people', label: '人数' },
    { prop: 'matchTitle', label: '关联约局' }, { prop: 'status', label: '状态', dict: 'gd_booking_status' }, { prop: 'checkinTime', label: '到店时间' },
    { prop: 'checkinBy', label: '核销人' }, { prop: 'feeMode', label: '台费方式', dict: 'gd_fee_mode' }, { prop: 'feeQty', label: '计费数量' }, { prop: 'feeAmount', label: '台费金额' },
    { prop: 'feeStatus', label: '台费状态', dict: 'gd_fee_status' }, { prop: 'feeChannel', label: '台费渠道', dict: 'gd_pay_channel' }, { prop: 'feeTime', label: '台费结清时间' }, { prop: 'cancelReason', label: '取消原因' }, { prop: 'createTime', label: '预约时间' }, { prop: 'remark', label: '备注', long: true }
  ],
  canEdit: r => r.status === 0,
  actions: [
    { label: '到店签到', perm: 'gd:tableBooking:checkin', show: r => r.status === 0 && r.bookDate === dayjs().format('YYYY-MM-DD'), click: async (r, c) => {
      await ElMessageBox.confirm(`确认【${r.memberName}】已到店（${r.tableName} ${r.slot}）？如需扣会员卡次数，请改用“扫码核销”。`, '到店签到', { closeOnClickModal: false })
      const res = await c.put('/admin/gd/tableBooking/checkin/' + r.id); ElMessage.success(res.msg); c.load() } },
    { label: '台费结算', perm: 'gd:tableBooking:fee', type: 'warning', show: r => r.status === 1 && (!r.feeStatus || r.feeStatus === 1), click: (r, c) => openFee(r, c) },
    { label: '取消', perm: 'gd:tableBooking:cancel', type: 'danger', show: r => r.status === 0, click: async (r, c) => {
      const { value } = await ElMessageBox.prompt('请填写取消原因（将通知会员）', '取消预约', { inputValue: '基地临时安排调整', closeOnClickModal: false })
      const res = await c.put(`/admin/gd/tableBooking/cancel/${r.id}?reason=${encodeURIComponent(value || '')}`); ElMessage.success(res.msg); c.load() } }
  ]
}
</script>

<style scoped>
.grid { border: 1px solid var(--gd-border); border-radius: 8px; overflow: hidden; max-height: 360px; overflow-y: auto; }
.row { display: flex; border-bottom: 1px solid var(--gd-border); }
.row:last-child { border-bottom: 0; }
.row.head { background: var(--el-fill-color-light); font-weight: 600; font-size: 13px; }
.tn { width: 150px; padding: 8px 10px; display: flex; flex-direction: column; flex-shrink: 0; }
.cell { flex: 1; text-align: center; padding: 8px 4px; border-left: 1px solid var(--gd-border); font-size: 13px; cursor: pointer; display: flex; flex-direction: column; justify-content: center; }
.row:not(.head) .cell { color: #34c759; }
.row:not(.head) .cell:hover { background: rgba(52, 199, 89, .08); }
.cell.busy { color: var(--gd-text-2) !important; background: var(--el-fill-color-lighter); cursor: not-allowed; }
.cell.past { color: var(--el-text-color-placeholder) !important; cursor: not-allowed; }
.cell.on { background: var(--el-color-primary) !important; color: #fff !important; font-weight: 600; }
i { font-style: normal; font-size: 11px; color: var(--gd-text-2); font-weight: 400; }
</style>
