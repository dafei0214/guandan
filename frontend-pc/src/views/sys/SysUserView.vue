<template>
  <ProCrudPage
    title="系统用户"
    api-url="/sys/users"
    detail-url="/sys/users/:id"
    template-url="/sys/users/template"
    import-url="/sys/users/import"
    export-url="/sys/users/export"
    export-name="系统用户与竞技选手清单"
    search-placeholder="账号 / 昵称 / 手机号"
    help-text="管理平台所有管理员、基地馆长与竞技选手。支持下载Excel导入模板批量建档，新增账号默认密码为 123456。"
    :perms="{ add: 'sys:user:add', edit: 'sys:user:edit', delete: 'sys:user:delete', import: 'sys:user:import', export: 'sys:user:export' }"
    :filters="filters"
    :columns="columns"
    :form-fields="formFields"
    :extra-actions="extraActions"
  />
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import ProCrudPage, { ColumnDef, ExtraActionDef, FilterDef, FormFieldDef } from '@/components/ProCrudPage.vue'

const roleOptions = ref<{ label: string; value: number }[]>([])

const filters: FilterDef[] = [
  {
    prop: 'memberCardType', label: '会员卡种', type: 'select',
    options: [
      { label: '985畅打年卡', value: 'CARD_985' },
      { label: '211竞技季卡', value: 'CARD_211' },
      { label: '普通选手', value: 'NONE' }
    ]
  },
  {
    prop: 'status', label: '状态', type: 'select',
    options: [{ label: '正常', value: 1 }, { label: '停用', value: 0 }]
  }
]

const columns: ColumnDef[] = [
  { prop: 'username', label: '登录账号', minWidth: 110, sortable: true, clickable: true },
  { prop: 'nickname', label: '昵称/姓名', minWidth: 115, sortable: true, clickable: true },
  { prop: 'phone', label: '手机号', minWidth: 112 },
  { prop: 'roleNames', label: '所属角色', minWidth: 115, formatter: (r) => (r.roleNames || []).join('、') || '-' },
  { prop: 'danName', label: '竞技段位', minWidth: 92, sortable: true },
  { prop: 'totalPoints', label: '竞技积分', width: 88, sortable: true, align: 'center' },
  {
    prop: 'memberCardType', label: '会员卡', width: 105, align: 'center',
    tagMap: {
      CARD_985: { label: '985年卡', type: 'warning' },
      CARD_211: { label: '211季卡', type: 'primary' },
      NONE: { label: '普通选手', type: 'info' }
    }
  },
  {
    prop: 'status', label: '状态', width: 72, sortable: true, align: 'center',
    tagMap: { 1: { label: '正常', type: 'success' }, 0: { label: '停用', type: 'danger' } }
  },
  { prop: 'createTime', label: '提交时间', width: 148, sortable: true }
]

const formFields = ref<FormFieldDef[]>([
  { prop: 'username', label: '登录账号', required: true, disableOnEdit: true },
  { prop: 'nickname', label: '选手昵称', required: true },
  { prop: 'password', label: '初始密码', placeholder: '新增不填默认 123456', disableOnEdit: true },
  { prop: 'phone', label: '手机号' },
  { prop: 'roleIds', label: '分配角色', type: 'select', multiple: true, options: [], defaultValue: [4] },
  { prop: 'danLevel', label: '段位等级(1-10)', type: 'number', min: 1, max: 10, defaultValue: 1 },
  { prop: 'totalPoints', label: '竞技积分', type: 'number', min: 0, max: 99999, defaultValue: 100 },
  {
    prop: 'memberCardType', label: '会员卡种', type: 'select', defaultValue: 'NONE',
    options: [
      { label: '普通选手', value: 'NONE' },
      { label: '211元竞技季卡', value: 'CARD_211' },
      { label: '985元畅打年卡', value: 'CARD_985' }
    ]
  },
  {
    prop: 'status', label: '账号状态', type: 'select', defaultValue: 1,
    options: [{ label: '正常启用', value: 1 }, { label: '停用', value: 0 }]
  },
  { prop: 'remark', label: '备注说明', full: true }
])

const extraActions: ExtraActionDef[] = [
  {
    key: 'resetPwd',
    label: '重置密码',
    type: 'warning',
    perm: 'sys:user:edit',
    handler: async (row) => {
      await ElMessageBox.confirm(`将账号「${row.username}」的密码重置为 123456 吗？`, '重置密码', { closeOnClickModal: false })
      await request.post(`/sys/users/${row.id}/reset-password`)
      ElMessage.success('密码已重置为 123456')
    }
  }
]

onMounted(async () => {
  const res: any = await request.get('/sys/roles/all')
  roleOptions.value = (res.data || []).map((r: any) => ({ label: r.roleName, value: r.id }))
  const roleField = formFields.value.find((f) => f.prop === 'roleIds')
  if (roleField) roleField.options = roleOptions.value
})
</script>
