<template>
  <CrudPage ref="crud" :config="config">
    <template #dialogs>
      <el-dialog v-model="issueVisible" :title="'发放优惠券 - ' + issue.name" width="560px" :close-on-click-modal="false">
        <el-form label-width="80px"><el-form-item label="会员"><RemoteSelect v-model="issue.memberIds" kind="member" multiple /></el-form-item></el-form>
        <template #footer><el-button @click="issueVisible = false">取消</el-button><el-button type="primary" @click="doIssue">确定发放</el-button></template>
      </el-dialog>
    </template>
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
import { reactive } from 'vue'
import { post } from '@/api/request'
import RemoteSelect from '@/components/RemoteSelect.vue'
const issueVisible = ref(false)
const issue = reactive({ templateId: null, name: '', memberIds: [] })
async function doIssue() {
  if (!issue.memberIds.length) return ElMessage.warning('请选择会员')
  const r = await post('/admin/gd/couponTemplate/issue', issue); ElMessage.success(r.msg); issueVisible.value = false; crud.value.load()
}
const config = {
  title: '优惠券模板', api: '/admin/gd/couponTemplate', perm: 'gd:couponTemplate', importable: true, nameField: 'name',
  help: '发放场景：\n· 邀请奖励-邀请人 / 被邀请人：好友通过邀请码注册后自动发放给双方\n· 新人注册：注册即送\n· 手动发放：在此页“发放”给指定会员\n· 掼豆兑换：设置“掼豆兑换价”后会员可用掼豆兑换（每月次数上限见参数配置）\n· 限时活动：在“营销活动”中配置限时领券\n免费券仅可在基地核销抵扣场地次数，不可兑换现金。',
  search: [{ prop: 'name', label: '券名称' }, { prop: 'issueScene', label: '发放场景', type: 'dict', dict: 'gd_issue_scene' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'name', label: '券名称', link: true, minWidth: 150 }, { prop: 'couponType', label: '类型', dict: 'gd_coupon_type' },
    { prop: 'freeTimes', label: '抵扣次数', minWidth: 90 }, { prop: 'validDays', label: '有效天数', minWidth: 90 }, { prop: 'issueScene', label: '发放场景', dict: 'gd_issue_scene', minWidth: 140 },
    { prop: 'totalCount', label: '发放/总量', formatter: r => `${r.issuedCount}/${r.totalCount < 0 ? '不限' : r.totalCount}`, minWidth: 100 },
    { prop: 'beanPrice', label: '掼豆兑换价', minWidth: 100, formatter: r => (r.beanPrice > 0 ? r.beanPrice + ' 豆' : '-') },
    { prop: 'baseName', label: '适用基地', sortable: false, minWidth: 150 }, { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 80 }, { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'name', label: '券名称', required: true }, { prop: 'couponType', label: '券类型', type: 'dict', dict: 'gd_coupon_type' },
    { prop: 'freeTimes', label: '抵扣次数', type: 'number', min: 1 }, { prop: 'validDays', label: '有效天数', type: 'number', min: 1 },
    { prop: 'issueScene', label: '发放场景', type: 'dict', dict: 'gd_issue_scene', required: true }, { prop: 'totalCount', label: '发放总量', type: 'number', min: -1, help: '-1 表示不限量' },
    { prop: 'baseId', label: '适用基地', type: 'base', help: '不选表示全部合作基地通用' },
    { prop: 'beanPrice', label: '掼豆兑换价', type: 'number', min: 0, help: '大于 0 时上架到 H5“掼豆兑换”，会员用掼豆兑换；0 表示不可兑换' }, { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' },
    { prop: 'description', label: '使用说明', type: 'textarea' }
  ],
  defaults: { beanPrice: 0, couponType: 1, freeTimes: 1, validDays: 30, issueScene: 4, totalCount: -1, status: 0 },
  actions: [{ label: '发放', perm: 'gd:couponTemplate:issue', show: r => r.status === 0, click: r => { issue.templateId = r.id; issue.name = r.name; issue.memberIds = []; issueVisible.value = true } }]
}
</script>
