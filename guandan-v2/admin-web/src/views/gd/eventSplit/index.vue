<template>
  <div style="display:flex;flex-direction:column;gap:12px">
    <el-card shadow="never">
      <div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap">
        <b>赛事 25%×4 四向分账 · 前 30% 奖池试算</b>
        <el-input-number v-model="evId" :min="1" size="small" placeholder="赛事ID" />
        <el-input-number v-model="players" :min="0" size="small" placeholder="人数(0=按单数)" />
        <el-button type="primary" size="small" @click="loadPool">试算奖池</el-button>
        <el-button type="success" size="small" plain @click="settlePool">标记核发奖池</el-button>
        <span style="margin-left:auto;font-size:12px;color:#909399">名次奖池 25% · 渠道俱乐部 25% · 平台留存 25% · 赛事运营 25%（只读防篡改）</span>
      </div>
      <div v-if="pool" class="pool-grid">
        <div class="pk"><b>¥{{ fmt(pool.grossAmount) }}</b><span>报名总额（{{ pool.orderCount }}单）</span></div>
        <div class="pk red"><b>¥{{ fmt(pool.poolAmount) }}</b><span>名次奖池 25%（前 {{ pool.winnerCount }} 名）</span></div>
        <div class="pk"><b>¥{{ fmt(pool.channelAmount) }}</b><span>渠道与俱乐部 25%</span></div>
        <div class="pk"><b>¥{{ fmt(pool.platformAmount) }}</b><span>平台留存 25%</span></div>
        <div class="pk"><b>¥{{ fmt(pool.opsAmount) }}</b><span>赛事运营 25%（含尾差）</span></div>
      </div>
      <el-table v-if="pool?.tiers?.length" :data="pool.tiers" size="small" border style="margin-top:10px">
        <el-table-column prop="rank" label="名次" width="76" :formatter="r => `第 ${r.rank} 名`" />
        <el-table-column prop="ratioPct" label="占比(%)" width="96" />
        <el-table-column prop="amount" label="折合金额(元)" width="120" />
        <el-table-column prop="beans" label="发放不可提现掼豆(10豆=1元)" />
      </el-table>
    </el-card>
    <CrudPage ref="crud" :config="config" />
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { get, post } from '@/api/request'

const crud = ref(), evId = ref(5), players = ref(0), pool = ref(null)
const fmt = v => Number(v || 0).toFixed(2)
async function loadPool() {
  pool.value = (await get('/admin/gd/eventSplit/preview-pool', { eventId: evId.value, players: players.value || undefined })).data
}
async function settlePool() {
  try {
    await ElMessageBox.confirm(`确认将赛事 #${evId.value} 待核发名次奖池标记为已发放？（遵循审资分离校验）`, '核发奖池', { type: 'warning' })
    const r = await post(`/admin/gd/eventSplit/settle-pool/${evId.value}`)
    ElMessage.success(r.msg || '核发完成'); crud.value?.load?.(); loadPool()
  } catch {}
}

const config = {
  title: '四向分账只读台账', api: '/admin/gd/eventSplit', perm: 'gd:eventSplit', noAdd: true, noEdit: true, noDelete: true,
  help: '只读防篡改账本：每笔赛事报名费支付成功后自动按 25%/25%/25%/25% 订单级拆分（尾差归赛事运营）；退款自动冲销。',
  search: [{ prop: 'orderNo', label: '来源单号' }, { prop: 'eventId', label: '赛事ID' }],
  columns: [
    { prop: 'orderNo', label: '支付单号', minWidth: 150 },
    { prop: 'eventId', label: '赛事ID', minWidth: 66 },
    { prop: 'eventName', label: '赛事名称', minWidth: 160, showOverflowTooltip: true },
    { prop: 'memberName', label: '选手', sortable: false, minWidth: 84 },
    { prop: 'grossAmount', label: '实付总额', type: 'money', minWidth: 88 },
    { prop: 'grossBeans', label: '折合豆', minWidth: 72 },
    { prop: 'poolAmount', label: '奖池25%', type: 'money', minWidth: 82 },
    { prop: 'channelAmount', label: '渠道25%', type: 'money', minWidth: 82 },
    { prop: 'platformAmount', label: '平台25%', type: 'money', minWidth: 82 },
    { prop: 'opsAmount', label: '运营25%', type: 'money', minWidth: 82 },
    { prop: 'poolSettled', label: '奖池状态', minWidth: 80, formatter: r => r.poolSettled === 1 ? '已核发' : '待发放' },
    { prop: 'status', label: '状态', minWidth: 80, formatter: r => r.status === 1 ? '已冲销' : '正常' },
    { prop: 'createTime', label: '入账时间', minWidth: 148 }
  ]
}
onMounted(loadPool)
</script>
<style scoped>
.pool-grid { display: grid; grid-template-columns: repeat(5, 1fr); gap: 10px; margin-top: 12px; }
.pk { background: #f8fafc; border-radius: 8px; padding: 10px 12px; text-align: center; }
.pk.red { background: #fef2f2; color: #b91c1c; }
.pk b { display: block; font-size: 18px; }
.pk span { font-size: 11.5px; color: #64748b; }
</style>
