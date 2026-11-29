<template>
  <div class="single-screen-page">
    <ProCrudPage
      ref="crudRef"
      title="基地入驻审核"
      api-url="/biz/base-applies"
      export-url="/biz/base-applies/export"
      export-name="基地入驻审核台账"
      search-placeholder="申请基地名称 / 联系人 / 地址"
      help-text="审核用户从移动端H5提交的合作基地入驻申请。审核通过后系统会自动在「合作基地管理」生成正式合作基地记录。"
      :can-add="false"
      :can-edit="false"
      :perms="{ delete: 'base:apply:delete', export: 'base:apply:export' }"
      :filters="[{
        prop: 'auditStatus', label: '审核状态', type: 'select',
        options: [{ label: '待审核', value: 0 }, { label: '已通过', value: 1 }, { label: '已驳回', value: 2 }]
      }]"
      :columns="columns"
      :extra-actions="extraActions"
      :action-width="180"
    />

    <el-dialog v-model="auditVisible" title="基地入驻资料审核" width="760px" :close-on-click-modal="false" class="wide-dialog">
      <div class="detail-grid" style="margin-bottom: 14px" v-if="auditTarget">
        <div class="detail-item"><span class="detail-label">申请基地</span><span class="detail-val"><b>{{ auditTarget.baseName }}</b></span></div>
        <div class="detail-item"><span class="detail-label">所在城市</span><span class="detail-val">{{ auditTarget.city }} · {{ auditTarget.tableCount }} 桌</span></div>
        <div class="detail-item full"><span class="detail-label">场地地址</span><span class="detail-val">{{ auditTarget.address }} ({{ auditTarget.longitude }}, {{ auditTarget.latitude }})</span></div>
        <div class="detail-item"><span class="detail-label">联系人</span><span class="detail-val">{{ auditTarget.contactName }} / {{ auditTarget.contactPhone }}</span></div>
        <div class="detail-item"><span class="detail-label">提交选手</span><span class="detail-val">{{ auditTarget.applyUserName }}</span></div>
        <div class="detail-item full"><span class="detail-label">合规承诺</span><span class="detail-val">{{ auditTarget.intro }}</span></div>
      </div>
      <el-form :model="auditForm" label-width="96px">
        <el-form-item label="审核结论" required>
          <el-radio-group v-model="auditForm.auditStatus">
            <el-radio :value="1">审核通过（自动建档为正式合作基地）</el-radio>
            <el-radio :value="2">驳回申请</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审核意见">
          <el-input v-model="auditForm.auditRemark" type="textarea" :rows="2" placeholder="请填写审核备注或驳回修改建议" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="auditVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAudit">提交审核结果</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import ProCrudPage, { ColumnDef, ExtraActionDef } from '@/components/ProCrudPage.vue'

const crudRef = ref()
const auditVisible = ref(false)
const submitting = ref(false)
const auditTarget = ref<any>(null)
const auditForm = reactive({ auditStatus: 1, auditRemark: '场地资质及绿色竞技规范审核通过，欢迎入驻！' })

const columns: ColumnDef[] = [
  { prop: 'baseName', label: '申请基地名称', minWidth: 170, sortable: true, clickable: true },
  { prop: 'city', label: '城市', width: 85 },
  { prop: 'address', label: '场地地址', minWidth: 185 },
  { prop: 'contactName', label: '联系人', width: 90 },
  { prop: 'contactPhone', label: '联系电话', width: 118 },
  { prop: 'tableCount', label: '桌数', width: 70, sortable: true, align: 'center' },
  {
    prop: 'auditStatus', label: '审核状态', width: 92, sortable: true, align: 'center',
    tagMap: { 0: { label: '待审核', type: 'warning' }, 1: { label: '已通过', type: 'success' }, 2: { label: '已驳回', type: 'danger' } }
  },
  { prop: 'auditRemark', label: '审核意见', minWidth: 160 },
  { prop: 'createTime', label: '提交时间', width: 148, sortable: true }
]

const extraActions: ExtraActionDef[] = [
  {
    key: 'audit',
    label: '审核',
    type: 'success',
    perm: 'base:apply:audit',
    show: (row) => row.auditStatus === 0,
    handler: (row) => {
      auditTarget.value = row
      auditForm.auditStatus = 1
      auditForm.auditRemark = '场地资质及绿色竞技规范审核通过，欢迎入驻！'
      auditVisible.value = true
    }
  }
]

async function submitAudit() {
  submitting.value = true
  try {
    const res: any = await request.put(`/biz/base-applies/${auditTarget.value.id}/audit`, auditForm)
    ElMessage.success(res.message)
    auditVisible.value = false
    crudRef.value?.loadData()
  } finally {
    submitting.value = false
  }
}
</script>
