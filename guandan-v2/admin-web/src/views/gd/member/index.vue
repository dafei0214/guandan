<template>
  <CrudPage ref="crud" :config="config">
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
import { post, put } from '@/api/request'
import { useDict } from '@/utils/dict'
import { h } from 'vue'
const dict = useDict('gd_rank_level')
async function openPoints(row) {
  const { value } = await ElMessageBox.prompt(`当前积分 ${row.points}，请输入调整值（正数增加，负数扣减）`, `积分调整 - ${row.nickname}`, {
    inputPattern: /^-?[1-9]\d{0,5}$/, inputErrorMessage: '请输入非零整数', closeOnClickModal: false })
  const r = await post('/admin/gd/member/points', { memberId: row.id, delta: Number(value), remark: '后台积分调整' })
  ElMessage.success('调整成功，当前积分 ' + r.data); crud.value.load()
}
async function openRank(row) {
  const opts = (dict.gd_rank_level || []).map(d => d.value + '=' + d.label).join('，')
  const { value } = await ElMessageBox.prompt(`段位对照：${opts}`, `修改段位 - ${row.nickname}`, {
    inputValue: String(row.rankLevel || 1), inputPattern: /^[1-8]$/, inputErrorMessage: '请输入 1-8', closeOnClickModal: false })
  await put('/admin/gd/member/rank', { memberId: row.id, level: Number(value), remark: '后台修改段位' })
  ElMessage.success('段位已修改'); crud.value.load()
}
async function resetPwd(row) {
  await ElMessageBox.confirm(`确定将【${row.nickname}】的密码重置为初始密码吗？`, '重置密码', { type: 'warning', closeOnClickModal: false })
  const r = await put('/admin/gd/member/resetPwd', { id: row.id }); ElMessage.success(r.msg)
}
const config = {
  title: '会员', api: '/admin/gd/member', perm: 'gd:member', importable: true, nameField: 'nickname',
  help: '会员即小程序/H5 用户。支持积分调整、段位修改（均留痕），导入时密码默认为参数“用户初始密码”。',
  search: [
    { prop: 'nickname', label: '昵称' }, { prop: 'phone', label: '手机号' },
    { prop: 'rankLevel', label: '段位', type: 'dict', dict: 'gd_rank_level' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' },
    { prop: 'city', label: '城市' }, { prop: 'inviteCode', label: '邀请码' }, { prop: 'createTime', label: '注册时间', type: 'daterange' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'nickname', label: '昵称', link: true },
    { prop: 'phone', label: '手机号', minWidth: 120 }, { prop: 'rankLevel', label: '段位', dict: 'gd_rank_level', minWidth: 80 },
    { prop: 'points', label: '积分', minWidth: 80 }, { prop: 'cardRemainTimes', label: '剩余免费次数', sortable: false },
    { prop: 'city', label: '城市', minWidth: 90 }, { prop: 'inviterName', label: '邀请人', sortable: false },
    { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 80 }, { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'phone', label: '手机号', required: true, lockOnEdit: true, rules: [{ pattern: /^1\d{10}$/, message: '手机号格式不正确' }] },
    { prop: 'nickname', label: '昵称', required: true }, { prop: 'realName', label: '真实姓名' },
    { prop: 'gender', label: '性别', type: 'radio', dict: 'sys_user_gender' }, { prop: 'city', label: '城市' },
    { prop: 'rankLevel', label: '段位', type: 'dict', dict: 'gd_rank_level', help: '修改段位将自动记录到“段位记录”' },
    { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' },
    { prop: 'password', label: '登录密码', type: 'password', addOnly: true, placeholder: '留空则使用初始密码' },
    { prop: 'avatar', label: '头像', type: 'image' }, { prop: 'remark', label: '备注', type: 'textarea' }
  ],
  detail: [
    { prop: 'id', label: 'ID' }, { prop: 'nickname', label: '昵称' }, { prop: 'phone', label: '手机号' }, { prop: 'realName', label: '真实姓名' },
    { prop: 'gender', label: '性别', dict: 'sys_user_gender' }, { prop: 'city', label: '城市' }, { prop: 'rankLevel', label: '段位', dict: 'gd_rank_level' },
    { prop: 'points', label: '积分' }, { prop: 'matchCount', label: '参赛次数' }, { prop: 'cardRemainTimes', label: '剩余免费次数' },
    { prop: 'inviteCode', label: '邀请码' }, { prop: 'inviterName', label: '邀请人' }, { prop: 'status', label: '状态', dict: 'sys_normal_disable' },
    { prop: 'lastLoginTime', label: '最后登录' }, { prop: 'createTime', label: '注册时间' }, { prop: 'avatar', label: '头像', type: 'image' }, { prop: 'remark', label: '备注', long: true }
  ],
  defaults: { gender: 0, status: 0, rankLevel: 1 },
  actions: [
    { label: '积分调整', perm: 'gd:member:points', click: row => openPoints(row) },
    { label: '修改段位', perm: 'gd:member:rank', click: row => openRank(row) },
    { label: '重置密码', perm: 'gd:member:edit', click: row => resetPwd(row) }
  ]
}
</script>
