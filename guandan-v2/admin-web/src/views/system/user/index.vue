<template>
  <CrudPage ref="crud" :config="config">
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()

const config = {
  title: '用户', api: '/admin/system/user', perm: 'system:user', importable: true, nameField: 'username',
  help: '后台管理员账号。新增时密码留空则使用参数配置中的“用户初始密码”。超级管理员（ID=1）不可删除和停用。',
  search: [{ prop: 'username', label: '登录账号' }, { prop: 'nickname', label: '昵称' }, { prop: 'phone', label: '手机号' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }, { prop: 'createTime', label: '创建时间', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'username', label: '登录账号', link: true }, { prop: 'nickname', label: '昵称' },
    { prop: 'roleNames', label: '角色', sortable: false, minWidth: 140 }, { prop: 'phone', label: '手机号', minWidth: 120 }, { prop: 'email', label: '邮箱', minWidth: 160 },
    { prop: 'baseName', label: '所属基地', sortable: false, minWidth: 150 }, { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 70 }, { prop: 'loginTime', label: '最后登录', minWidth: 160 }, { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'username', label: '登录账号', required: true, lockOnEdit: true }, { prop: 'nickname', label: '昵称', required: true },
    { prop: 'password', label: '登录密码', type: 'password', addOnly: true, placeholder: '留空则使用初始密码' },
    { prop: 'roleIds', label: '角色', type: 'role', multiple: true, required: true }, { prop: 'phone', label: '手机号' }, { prop: 'email', label: '邮箱' },
    { prop: 'baseId', label: '所属基地', type: 'base', help: '仅“基地馆长”角色需要：绑定后该账号只能查看和核销本基地的会员卡、订单、核销记录与约局' },
    { prop: 'gender', label: '性别', type: 'radio', dict: 'sys_user_gender' }, { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' },
    { prop: 'avatar', label: '头像', type: 'image' }, { prop: 'remark', label: '备注', type: 'textarea' }
  ],
  detail: [{ prop: 'id', label: 'ID' }, { prop: 'username', label: '登录账号' }, { prop: 'nickname', label: '昵称' }, { prop: 'roleNames', label: '角色' }, { prop: 'baseName', label: '所属基地' }, { prop: 'phone', label: '手机号' }, { prop: 'email', label: '邮箱' }, { prop: 'gender', label: '性别', dict: 'sys_user_gender' }, { prop: 'status', label: '状态', dict: 'sys_normal_disable' }, { prop: 'loginIp', label: '最后登录IP' }, { prop: 'loginTime', label: '最后登录时间' }, { prop: 'createTime', label: '创建时间' }, { prop: 'remark', label: '备注' }],
  defaults: { gender: 0, status: 0, roleIds: [] },
  canDelete: r => r.id !== 1,
  actions: [{ label: '重置密码', perm: 'system:user:resetPwd', click: async (r, c) => {
    const { value } = await ElMessageBox.prompt(`为【${r.nickname}】设置新密码（留空使用初始密码）`, '重置密码', { inputType: 'password', inputPattern: /^$|^(?=.*[A-Za-z])(?=.*\d).{6,20}$/, inputErrorMessage: '6-20位，需包含字母和数字', closeOnClickModal: false })
    const res = await c.put('/admin/system/user/resetPwd', { id: r.id, password: value }); ElMessage.success(res.msg) } }]
}
</script>
