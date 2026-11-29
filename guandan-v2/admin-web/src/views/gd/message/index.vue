<template>
  <CrudPage ref="crud" :config="config">
    <template #dialogs>
      <el-dialog v-model="sendVisible" title="发送系统通知" width="600px" :close-on-click-modal="false">
        <el-form label-width="90px">
          <el-form-item label="接收会员"><RemoteSelect v-model="msg.memberIds" kind="member" multiple placeholder="不选则发送给全部正常会员" /></el-form-item>
          <el-form-item label="标题"><el-input v-model="msg.title" maxlength="50" show-word-limit /></el-form-item>
          <el-form-item label="内容"><el-input v-model="msg.content" type="textarea" :rows="4" maxlength="500" show-word-limit /></el-form-item>
          <el-form-item label="订阅消息"><el-switch v-model="msg.subscribe" active-text="同时推送微信订阅消息" /></el-form-item>
        </el-form>
        <template #footer><el-button @click="sendVisible = false">取消</el-button><el-button type="primary" @click="send">发送</el-button></template>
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
const sendVisible = ref(false)
const msg = reactive({ title: '', content: '', memberIds: [], subscribe: false })
async function send() {
  if (!msg.title || !msg.content) return ElMessage.warning('请填写标题和内容')
  const r = await post('/admin/gd/message/broadcast', msg); ElMessage.success(r.msg); sendVisible.value = false; crud.value.load()
}
const config = {
  title: '消息', api: '/admin/gd/message', perm: 'gd:message', noAdd: true, noEdit: true,
  help: '站内消息与微信订阅消息推送记录。“订阅消息推送”为模拟推送时表示尚未接入小程序订阅消息（参数 gd.wx.subscribe.enabled）。',
  search: [
    { prop: 'memberId', label: '会员', type: 'member' }, { prop: 'msgType', label: '消息类型', type: 'dict', dict: 'gd_msg_type' }, { prop: 'title', label: '标题' },
    { prop: 'readFlag', label: '已读', type: 'dict', dict: 'sys_yes_no' }, { prop: 'wxStatus', label: '推送状态', type: 'dict', dict: 'gd_wx_status' }, { prop: 'createTime', label: '发送时间', type: 'daterange' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 70 }, { prop: 'memberName', label: '会员', sortable: false }, { prop: 'msgType', label: '类型', dict: 'gd_msg_type', minWidth: 90 },
    { prop: 'title', label: '标题', link: true, minWidth: 150 }, { prop: 'content', label: '内容', minWidth: 260 }, { prop: 'readFlag', label: '已读', dict: 'sys_yes_no', minWidth: 70 },
    { prop: 'wxStatus', label: '订阅消息', dict: 'gd_wx_status', minWidth: 90 }, { prop: 'createTime', label: '发送时间', minWidth: 160 }
  ],
  toolbar: [{ label: '发送通知', perm: 'gd:message:add', type: 'primary', plain: false, icon: 'Promotion', click: () => (sendVisible.value = true) }]
}
</script>
