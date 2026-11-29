<template>
  <div class="page">
    <div class="gd-card search-card">
      <el-form inline @submit.prevent>
        <el-form-item label="菜单名称"><el-input v-model="q" placeholder="请输入菜单名称" clearable style="width:200px" @keyup.enter="load" /></el-form-item>
        <el-form-item><el-button type="primary" icon="Search" @click="load">查询</el-button><el-button icon="RefreshLeft" @click="q = ''; load()">重置</el-button></el-form-item>
      </el-form>
    </div>
    <div class="gd-card table-card">
      <div class="toolbar">
        <el-button v-perm="'system:menu:add'" type="primary" icon="Plus" @click="openForm()">新增</el-button>
        <el-button plain icon="Sort" @click="toggleExpand">展开/折叠</el-button>
        <div class="spacer" />
        <HelpTip :width="360" content="菜单为二级结构：一级“目录”（左侧分组，不可点击）→ 二级“菜单”（功能页面）→ “按钮”（页面内操作权限）。组件路径对应前端 views 下的页面文件，如 gd/member/index。" />
        <el-button circle icon="Refresh" @click="load" />
      </div>
      <div class="table-wrap">
        <el-table v-if="show" v-loading="loading" :data="rows" row-key="id" height="100%" border :default-expand-all="expand" :tree-props="{ children: 'children' }">
          <el-table-column prop="menuName" label="菜单名称" min-width="200" show-overflow-tooltip>
            <template #default="{ row }"><el-icon v-if="row.icon" style="vertical-align:-2px;margin-right:4px"><component :is="row.icon" /></el-icon><span class="link-cell" @click="detail(row)">{{ row.menuName }}</span></template>
          </el-table-column>
          <el-table-column prop="menuType" label="类型" min-width="80"><template #default="{ row }"><el-tag size="small" :type="{ M: 'info', C: 'primary', F: 'warning' }[row.menuType]">{{ { M: '目录', C: '菜单', F: '按钮' }[row.menuType] }}</el-tag></template></el-table-column>
          <el-table-column prop="sort" label="排序" min-width="60" />
          <el-table-column prop="perms" label="权限标识" min-width="180" show-overflow-tooltip />
          <el-table-column prop="path" label="路由地址" min-width="110" show-overflow-tooltip />
          <el-table-column prop="component" label="组件路径" min-width="170" show-overflow-tooltip />
          <el-table-column label="状态" min-width="70"><template #default="{ row }"><DictTag type="sys_normal_disable" :value="row.status" /></template></el-table-column>
          <el-table-column label="操作" width="200" align="center" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.menuType !== 'F'" v-perm="'system:menu:add'" link type="primary" @click="openForm(null, row)">新增下级</el-button>
              <el-button v-perm="'system:menu:edit'" link type="primary" @click="openForm(row)">编辑</el-button>
              <el-button v-perm="'system:menu:remove'" link type="danger" @click="remove(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>
    <el-dialog v-model="visible" :title="form.id ? '编辑菜单' : '新增菜单'" width="760px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="24"><el-form-item label="上级菜单">
            <el-tree-select v-model="form.parentId" :data="parentOptions" :props="{ label: 'menuName', value: 'id', children: 'children' }" check-strictly style="width:100%" />
          </el-form-item></el-col>
          <el-col :span="24"><el-form-item label="菜单类型"><el-radio-group v-model="form.menuType"><el-radio value="M">目录</el-radio><el-radio value="C">菜单</el-radio><el-radio value="F">按钮</el-radio></el-radio-group></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="菜单名称" prop="menuName" :rules="[{ required: true, message: '请输入名称' }]"><el-input v-model="form.menuName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="排序"><el-input-number v-model="form.sort" :min="0" style="width:100%" /></el-form-item></el-col>
          <el-col v-if="form.menuType !== 'F'" :span="12"><el-form-item label="图标"><el-input v-model="form.icon" placeholder="Element Plus 图标名，如 User"><template #prefix><el-icon v-if="form.icon"><component :is="form.icon" /></el-icon></template></el-input></el-form-item></el-col>
          <el-col v-if="form.menuType !== 'F'" :span="12"><el-form-item label="路由地址"><el-input v-model="form.path" :placeholder="form.menuType === 'M' ? '如 /member' : '如 member'" /></el-form-item></el-col>
          <el-col v-if="form.menuType === 'C'" :span="12"><el-form-item label="组件路径"><el-input v-model="form.component" placeholder="如 gd/member/index" /></el-form-item></el-col>
          <el-col v-if="form.menuType !== 'M'" :span="12"><el-form-item label="权限标识"><el-input v-model="form.perms" placeholder="如 gd:member:add" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio :value="0">正常</el-radio><el-radio :value="1">停用</el-radio></el-radio-group></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer><el-button @click="visible = false">取消</el-button><el-button type="primary" @click="submit">保存</el-button></template>
    </el-dialog>
    <el-dialog v-model="detailVisible" title="菜单详情" width="640px" :close-on-click-modal="false">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="名称">{{ cur.menuName }}</el-descriptions-item><el-descriptions-item label="类型">{{ { M: '目录', C: '菜单', F: '按钮' }[cur.menuType] }}</el-descriptions-item>
        <el-descriptions-item label="路由">{{ cur.path || '-' }}</el-descriptions-item><el-descriptions-item label="组件">{{ cur.component || '-' }}</el-descriptions-item>
        <el-descriptions-item label="权限标识">{{ cur.perms || '-' }}</el-descriptions-item><el-descriptions-item label="排序">{{ cur.sort }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ cur.createTime }}</el-descriptions-item><el-descriptions-item label="下级数量">{{ cur.children?.length || 0 }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>
<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { get, post, put, del } from '@/api/request'
import DictTag from '@/components/DictTag.vue'
import HelpTip from '@/components/HelpTip.vue'
const rows = ref([]), loading = ref(false), q = ref(''), expand = ref(false), show = ref(true)
const visible = ref(false), form = ref({}), formRef = ref(), detailVisible = ref(false), cur = ref({})
const parentOptions = computed(() => [{ id: 0, menuName: '顶级目录', children: strip(rows.value) }])
const strip = l => l.filter(x => x.menuType !== 'F').map(x => ({ ...x, children: strip(x.children || []) }))
async function load() { loading.value = true; try { rows.value = (await get('/admin/system/menu/tree', { menuName: q.value })).data } finally { loading.value = false } }
function toggleExpand() { expand.value = !expand.value; show.value = false; nextTick(() => (show.value = true)) }
function detail(r) { cur.value = r; detailVisible.value = true }
function openForm(row, parent) {
  form.value = row ? { ...row, children: undefined } : { parentId: parent ? parent.id : 0, menuType: parent ? (parent.menuType === 'M' ? 'C' : 'F') : 'M', sort: 0, status: 0, visible: 0 }
  visible.value = true
}
async function submit() {
  await formRef.value.validate()
  const r = form.value.id ? await put('/admin/system/menu', form.value) : await post('/admin/system/menu', form.value)
  ElMessage.success(r.msg); visible.value = false; load()
}
async function remove(row) {
  await ElMessageBox.confirm(`确定删除【${row.menuName}】吗？`, '删除确认', { type: 'warning', closeOnClickModal: false })
  await del('/admin/system/menu/' + row.id); ElMessage.success('删除成功'); load()
}
onMounted(load)
</script>
