<template>
  <div class="single-screen-page">
    <ProCrudPage
      ref="crudRef"
      title="基地核销记录"
      api-url="/biz/verify-records"
      export-url="/biz/verify-records/export"
      export-name="基地次卡核销台账"
      search-placeholder="核销码 / 会员昵称 / 核销基地"
      help-text="记录基地老板扫码核销与后台手动扣次流水。点击「扫码/后台核销扣次」可立即完成一次真实扣次并同步更新该会员在该基地的剩余次数。"
      :can-add="false"
      :can-edit="false"
      :perms="{ delete: 'member:verify:delete', export: 'member:verify:export' }"
      :filters="[{
        prop: 'verifyType', label: '核销方式', type: 'select',
        options: [{ label: '基地扫码核销', value: 'SCAN' }, { label: '后台手动扣次', value: 'ADMIN' }]
      }]"
      :columns="columns"
    >
      <template #toolbar-extra>
        <el-button v-perm="'member:verify:scan'" type="primary" @click="verifyVisible = true">
          <el-icon><Stamp /></el-icon>扫码 / 后台核销扣次
        </el-button>
      </template>
    </ProCrudPage>

    <el-dialog v-model="verifyVisible" title="基地次卡扫码核销 / 后台扣次" width="740px" :close-on-click-modal="false" class="wide-dialog">
      <el-form :model="vForm" label-width="110px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="核销会员" required>
              <el-select v-model="vForm.userId" filterable placeholder="选择会员选手" style="width: 100%">
                <el-option v-for="u in users" :key="u.id" :label="`${u.nickname} (${u.username})`" :value="u.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="核销合作基地" required>
              <el-select v-model="vForm.baseId" filterable placeholder="选择扣次基地" style="width: 100%">
                <el-option v-for="b in bases" :key="b.id" :label="b.baseName" :value="b.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="核销方式" required>
              <el-select v-model="vForm.verifyType" style="width: 100%">
                <el-option value="SCAN" label="基地老板扫码核销" />
                <el-option value="ADMIN" label="管理员后台扣次" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="本次扣减次数" required>
              <el-input-number v-model="vForm.verifyTimes" :min="1" :max="10" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="会员核销码">
              <el-input v-model="vForm.verifyCode" placeholder="选填，扫码自动识别" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="备注">
              <el-input v-model="vForm.remark" placeholder="核销备注" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="verifyVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitVerify">确认扣次核销</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import ProCrudPage, { ColumnDef } from '@/components/ProCrudPage.vue'

const crudRef = ref()
const verifyVisible = ref(false)
const submitting = ref(false)
const users = ref<any[]>([])
const bases = ref<any[]>([])
const vForm = reactive({ userId: undefined as any, baseId: undefined as any, verifyType: 'SCAN', verifyTimes: 1, verifyCode: '', remark: '' })

const columns: ColumnDef[] = [
  { prop: 'verifyCode', label: '核销凭证码', minWidth: 118, clickable: true },
  { prop: 'userNickname', label: '会员昵称', minWidth: 112, clickable: true },
  { prop: 'baseName', label: '核销合作基地', minWidth: 175 },
  { prop: 'verifyTimes', label: '扣减次数', width: 88, sortable: true, align: 'center', formatter: (r) => `-${r.verifyTimes} 次` },
  { prop: 'afterRemaining', label: '核销前→后', width: 112, align: 'center', formatter: (r) => `${r.beforeRemaining} → ${r.afterRemaining} 次` },
  {
    prop: 'verifyType', label: '核销方式', width: 115, sortable: true, align: 'center',
    tagMap: { SCAN: { label: '基地扫码核销', type: 'success' }, ADMIN: { label: '后台手动扣次', type: 'warning' } }
  },
  { prop: 'operatorName', label: '操作人', width: 115 },
  { prop: 'createTime', label: '核销时间', width: 148, sortable: true }
]

async function submitVerify() {
  if (!vForm.userId || !vForm.baseId) { ElMessage.warning('请选择核销会员和基地'); return }
  submitting.value = true
  try {
    const res: any = await request.post('/biz/verify-records/deduct', vForm)
    ElMessage.success(res.message)
    verifyVisible.value = false
    crudRef.value?.loadData()
  } finally { submitting.value = false }
}

onMounted(async () => {
  const [uRes, bRes]: any = await Promise.all([
    request.get('/sys/users', { params: { pageNum: 1, pageSize: 50 } }),
    request.get('/biz/bases/options')
  ])
  users.value = uRes.data?.records || []
  bases.value = bRes.data || []
})
</script>
