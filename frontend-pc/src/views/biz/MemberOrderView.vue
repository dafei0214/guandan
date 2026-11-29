<template>
  <div class="single-screen-page">
    <ProCrudPage
      ref="crudRef"
      title="会员充值订单"
      api-url="/biz/member-orders"
      export-url="/biz/member-orders/export"
      export-name="会员211_985卡充值订单"
      search-placeholder="订单编号 / 会员昵称"
      help-text="查看 985元畅打年卡与 211元竞技季卡的全部充值记录，支持后台为指定选手补单开卡并自动按基地维度派发免费次数。"
      :can-add="false"
      :perms="{ edit: 'member:order:edit', delete: 'member:order:delete', export: 'member:order:export' }"
      :filters="[{
        prop: 'cardType', label: '会员卡种', type: 'select',
        options: [{ label: '985畅打年卡', value: 'CARD_985' }, { label: '211竞技季卡', value: 'CARD_211' }]
      }]"
      :columns="columns"
      :form-fields="editFields"
    >
      <template #toolbar-extra>
        <el-button v-perm="'member:order:add'" type="primary" @click="grantVisible = true">
          <el-icon><Plus /></el-icon>后台开卡补单
        </el-button>
      </template>
    </ProCrudPage>

    <el-dialog v-model="grantVisible" title="后台为选手开通 211/985 会员卡" width="680px" :close-on-click-modal="false" class="wide-dialog">
      <el-form :model="grantForm" label-width="108px">
        <el-form-item label="选择选手" required>
          <el-select v-model="grantForm.userId" filterable placeholder="搜索选手姓名/账号" style="width: 100%">
            <el-option v-for="u in users" :key="u.id" :label="`${u.nickname} (${u.username})`" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="开通卡种" required>
          <el-radio-group v-model="grantForm.cardType">
            <el-radio value="CARD_211">211元竞技季卡（90天 · 各基地配发5次）</el-radio>
            <el-radio value="CARD_985">985元畅打年卡（365天 · 各基地配发12次）</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注说明">
          <el-input v-model="grantForm.remark" placeholder="如：线下合作基地缴费补录" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="grantVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitGrant">确认开通并派发基地次卡</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import ProCrudPage, { ColumnDef, FormFieldDef } from '@/components/ProCrudPage.vue'

const crudRef = ref()
const grantVisible = ref(false)
const submitting = ref(false)
const users = ref<any[]>([])
const grantForm = reactive({ userId: undefined as any, cardType: 'CARD_985', payChannel: 'ADMIN_GRANT', remark: '管理员后台开通会员并自动派发基地次卡' })

const columns: ColumnDef[] = [
  { prop: 'orderNo', label: '订单编号', minWidth: 165, clickable: true },
  { prop: 'userNickname', label: '会员昵称', minWidth: 115, clickable: true },
  { prop: 'cardName', label: '会员卡名称', minWidth: 135 },
  { prop: 'amount', label: '金额(元)', width: 92, sortable: true, align: 'center', formatter: (r) => `¥${r.amount}` },
  { prop: 'grantTimesPerBase', label: '单基地次卡', width: 96, align: 'center', formatter: (r) => `${r.grantTimesPerBase} 次/馆` },
  { prop: 'payChannel', label: '渠道', width: 105, align: 'center' },
  {
    prop: 'payStatus', label: '状态', width: 82, sortable: true, align: 'center',
    tagMap: { 1: { label: '已生效', type: 'success' }, 0: { label: '待支付', type: 'warning' }, 2: { label: '已取消', type: 'info' } }
  },
  { prop: 'createTime', label: '提交时间', width: 148, sortable: true }
]

const editFields: FormFieldDef[] = [
  { prop: 'orderNo', label: '订单编号', disableOnEdit: true },
  { prop: 'payStatus', label: '订单状态', type: 'select', options: [{ label: '已生效', value: 1 }, { label: '待支付', value: 0 }, { label: '已取消', value: 2 }] },
  { prop: 'remark', label: '备注说明', type: 'textarea', full: true }
]

async function submitGrant() {
  if (!grantForm.userId) { ElMessage.warning('请选择选手'); return }
  submitting.value = true
  try {
    const res: any = await request.post('/biz/member-orders/purchase', grantForm)
    ElMessage.success(res.message)
    grantVisible.value = false
    crudRef.value?.loadData()
  } finally { submitting.value = false }
}

onMounted(async () => {
  const res: any = await request.get('/sys/users', { params: { pageNum: 1, pageSize: 50 } })
  users.value = res.data?.records || []
})
</script>
