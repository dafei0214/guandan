<template>
  <div class="page">
    <div class="gd-card search-card">
      <el-form inline @submit.prevent>
        <el-form-item label="登录账号"><el-input v-model="q" placeholder="请输入账号" clearable style="width:200px" @keyup.enter="load" /></el-form-item>
        <el-form-item label="用户类型"><el-select v-model="type" clearable placeholder="全部" style="width:160px"><el-option label="后台用户" value="admin" /><el-option label="会员用户" value="app" /></el-select></el-form-item>
        <el-form-item><el-button type="primary" icon="Search" @click="load">查询</el-button><el-button icon="RefreshLeft" @click="q = ''; type = ''; load()">重置</el-button></el-form-item>
      </el-form>
    </div>
    <div class="gd-card table-card">
      <div class="toolbar"><span class="text-2">当前在线会话 {{ filtered.length }} 个</span><div class="spacer" /><HelpTip content="展示 Redis 中有效的登录令牌，含后台用户与H5会员。强制下线后对方需重新登录。" /><el-button circle icon="Refresh" @click="load" /></div>
      <div class="table-wrap">
        <el-table v-loading="loading" :data="pageRows" height="100%" border stripe>
          <el-table-column type="index" label="序号" width="60" align="center" :index="i => (page - 1) * size + i + 1" />
          <el-table-column prop="username" label="登录账号" min-width="120" sortable />
          <el-table-column prop="nickname" label="昵称" min-width="110" show-overflow-tooltip />
          <el-table-column label="用户类型" min-width="90"><template #default="{ row }"><DictTag type="sys_user_type" :value="row.userType" /></template></el-table-column>
          <el-table-column prop="ip" label="IP" min-width="120" />
          <el-table-column prop="browser" label="浏览器" min-width="80" />
          <el-table-column prop="os" label="系统" min-width="80" />
          <el-table-column label="保持30天" min-width="80"><template #default="{ row }">{{ row.rememberMe ? '是' : '否' }}</template></el-table-column>
          <el-table-column label="登录时间" min-width="160" sortable :sort-method="(a, b) => a.loginTime - b.loginTime"><template #default="{ row }">{{ fmtTime(row.loginTime) }}</template></el-table-column>
          <el-table-column label="过期时间" min-width="160"><template #default="{ row }">{{ fmtTime(row.expireTime) }}</template></el-table-column>
          <el-table-column label="操作" width="100" align="center" fixed="right">
            <template #default="{ row }"><el-button v-perm="'monitor:online:forceLogout'" link type="danger" @click="kick(row)">强制下线</el-button></template>
          </el-table-column>
        </el-table>
      </div>
      <div class="pager"><el-pagination v-model:current-page="page" v-model:page-size="size" :total="filtered.length" :page-sizes="[10, 20, 50]" :pager-count="11" background layout="total, sizes, prev, pager, next, jumper" /></div>
    </div>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { get, del } from '@/api/request'
import { fmtTime } from '@/utils'
import DictTag from '@/components/DictTag.vue'
import HelpTip from '@/components/HelpTip.vue'
const list = ref([]), loading = ref(false), q = ref(''), type = ref(''), page = ref(1), size = ref(10)
const filtered = computed(() => list.value.filter(x => !type.value || x.userType === type.value))
const pageRows = computed(() => filtered.value.slice((page.value - 1) * size.value, page.value * size.value))
async function load() { loading.value = true; try { list.value = (await get('/admin/monitor/online', { username: q.value })).data; page.value = 1 } finally { loading.value = false } }
async function kick(row) {
  await ElMessageBox.confirm(`确定强制【${row.username}】下线吗？`, '提示', { type: 'warning', closeOnClickModal: false })
  await del('/admin/monitor/online/' + row.sessionId); ElMessage.success('已强制下线'); load()
}
onMounted(load)
</script>
