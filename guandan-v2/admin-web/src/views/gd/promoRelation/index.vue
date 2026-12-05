<template>
  <CrudPage ref="crud" :config="config">
    <template #dialogs>
      <el-dialog v-model="rb.visible" title="人工改绑推广关系" width="460px" :close-on-click-modal="false">
        <el-form label-width="96px">
          <el-form-item label="目标会员"><b>{{ rb.row?.memberName }}（#{{ rb.row?.memberId }}）</b></el-form-item>
          <el-form-item label="原推广人"><span>{{ rb.row?.promoterName || '-' }}</span></el-form-item>
          <el-form-item label="新推广人ID" required>
            <el-input-number v-model="rb.newPromoterId" :min="1" :controls="false" style="width:100%" placeholder="输入新推广人会员ID" />
          </el-form-item>
          <el-form-item label="改绑原因" required>
            <el-input v-model="rb.reason" type="textarea" :rows="3" maxlength="200" placeholder="必填，将记入归属备注与操作日志" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="rb.visible = false">取消</el-button>
          <el-button type="primary" :loading="rb.busy" @click="doRebind">确认改绑</el-button>
        </template>
      </el-dialog>
    </template>
  </CrudPage>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { post } from '@/api/request'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const rb = reactive({ visible: false, row: null, newPromoterId: null, reason: '', busy: false })

async function doRebind() {
  if (!rb.newPromoterId || !rb.reason.trim()) return ElMessage.warning('请填写新推广人ID和改绑原因')
  rb.busy = true
  try {
    await post('/admin/gd/promoRelation/rebind', { memberId: rb.row.memberId, newPromoterId: rb.newPromoterId, reason: rb.reason.trim() })
    ElMessage.success('改绑成功，代理链已自动重算')
    rb.visible = false
    crud.value.load()
  } finally { rb.busy = false }
}

const config = {
  title: '推广关系',
  api: '/admin/gd/promoRelation',
  perm: 'gd:promoRelation',
  nameField: 'memberName',
  noAdd: true,
  noEdit: true,
  noDelete: true,
  help: '已合并历史“邀请记录”。每位会员仅有一条唯一归属记录，锁客期默认 365 天（gd.promo.lockDays）。人工改绑自动拦截自邀与成环并写入风控记录。',
  search: [
    { prop: 'memberId', label: '会员', type: 'member' },
    { prop: 'promoterId', label: '直属推广人', type: 'member' },
    { prop: 'channelCode', label: '渠道码' },
    { prop: 'firstOrderDone', label: '已首单', type: 'select', options: [{ label: '否', value: 0 }, { label: '是', value: 1 }] }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 },
    { prop: 'memberName', label: '会员昵称', link: true, sortable: false, minWidth: 105 },
    { prop: 'promoterName', label: '直属推广人', sortable: false, minWidth: 105 },
    { prop: 'agentL2Name', label: '二级代理', sortable: false, minWidth: 96 },
    { prop: 'agentL1Name', label: '一级代理', sortable: false, minWidth: 96 },
    { prop: 'channelCode', label: '渠道码', minWidth: 105 },
    { prop: 'bindSource', label: '来源', minWidth: 78 },
    { prop: 'firstOrderDone', label: '首单', minWidth: 70, formatter: r => r.firstOrderDone === 1 ? '已首单' : '未首单' },
    { prop: 'bindTime', label: '绑定时间', minWidth: 150 },
    { prop: 'lockExpire', label: '锁客到期', minWidth: 150 }
  ],
  detail: [
    { prop: 'id', label: 'ID' }, { prop: 'memberName', label: '会员' }, { prop: 'promoterName', label: '直属推广人' },
    { prop: 'agentL2Name', label: '二级代理' }, { prop: 'agentL1Name', label: '一级代理' }, { prop: 'channelCode', label: '渠道码' },
    { prop: 'bindSource', label: '绑定来源' }, { prop: 'bindTime', label: '绑定时间' }, { prop: 'lockExpire', label: '锁客到期' },
    { prop: 'firstOrderTime', label: '首单时间' }, { prop: 'remark', label: '备注/改绑记录', long: true }
  ],
  actions: [
    {
      label: '人工改绑',
      type: 'warning',
      perm: 'gd:promoRelation:edit',
      click: r => { rb.row = r; rb.newPromoterId = null; rb.reason = ''; rb.visible = true }
    }
  ]
}
</script>
