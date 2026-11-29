<template>
  <div class="single-screen-page">
    <ProCrudPage
      ref="crudRef"
      title="角色管理"
      api-url="/sys/roles"
      search-placeholder="角色名称 / 编码"
      help-text="点击操作栏「页面/按钮权限」可为每个角色细粒度勾选二级功能页面及页内所有按钮权限（如新增、导入、导出、日志清空等），保存后立即生效。"
      :perms="{ add: 'sys:role:add', edit: 'sys:role:edit', delete: 'sys:role:delete' }"
      :filters="[{ prop: 'status', label: '状态', type: 'select', options: [{ label: '启用', value: 1 }, { label: '停用', value: 0 }] }]"
      :columns="columns"
      :form-fields="formFields"
      :extra-actions="extraActions"
      :action-width="225"
    />

    <!-- 页面与按钮权限树配置弹窗（点击外部区域不关闭） -->
    <el-dialog
      v-model="permVisible"
      :title="`配置页面与按钮权限 · ${currentRole?.roleName || ''}`"
      width="860px"
      :close-on-click-modal="false"
      class="wide-dialog"
    >
      <div class="perm-tip-bar">
        <span>请勾选该角色可访问的二级功能页面及页面内精细按钮权限（一级目录仅作分组归类）</span>
        <div style="display: flex; gap: 6px">
          <el-button size="small" @click="checkAll">全选</el-button>
          <el-button size="small" @click="clearAll">全不选</el-button>
        </div>
      </div>
      <div class="tree-wrap">
        <el-tree
          ref="treeRef"
          :data="menuTree"
          node-key="id"
          show-checkbox
          default-expand-all
          :props="{ label: 'menuName', children: 'children' }"
        >
          <template #default="{ data }">
            <span class="tree-node-row">
              <el-tag
                size="small"
                :type="data.menuType === 'D' ? 'info' : (data.menuType === 'M' ? 'primary' : 'warning')"
                effect="light"
              >
                {{ data.menuType === 'D' ? '目录' : (data.menuType === 'M' ? '页面' : '按钮') }}
              </el-tag>
              <span>{{ data.menuName }}</span>
              <code v-if="data.permCode" class="perm-code">{{ data.permCode }}</code>
            </span>
          </template>
        </el-tree>
      </div>
      <template #footer>
        <el-button @click="permVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingPerm" @click="savePerm">保存权限配置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import ProCrudPage, { ColumnDef, ExtraActionDef, FormFieldDef } from '@/components/ProCrudPage.vue'

const crudRef = ref()
const permVisible = ref(false)
const savingPerm = ref(false)
const currentRole = ref<any>(null)
const menuTree = ref<any[]>([])
const treeRef = ref<any>()

const columns: ColumnDef[] = [
  { prop: 'roleCode', label: '角色编码', minWidth: 130, sortable: true, clickable: true },
  { prop: 'roleName', label: '角色名称', minWidth: 140, sortable: true, clickable: true },
  { prop: 'description', label: '角色职责说明', minWidth: 260 },
  { prop: 'sortOrder', label: '排序', width: 76, sortable: true, align: 'center' },
  {
    prop: 'status', label: '状态', width: 80, sortable: true, align: 'center',
    tagMap: { 1: { label: '启用', type: 'success' }, 0: { label: '停用', type: 'danger' } }
  },
  { prop: 'createTime', label: '提交时间', width: 155, sortable: true }
]

const formFields: FormFieldDef[] = [
  { prop: 'roleCode', label: '角色编码', required: true, disableOnEdit: true },
  { prop: 'roleName', label: '角色名称', required: true },
  { prop: 'sortOrder', label: '显示排序', type: 'number', min: 1, max: 99, defaultValue: 10 },
  { prop: 'status', label: '启用状态', type: 'select', defaultValue: 1, options: [{ label: '启用', value: 1 }, { label: '停用', value: 0 }] },
  { prop: 'description', label: '职责说明', type: 'textarea', full: true }
]

const extraActions: ExtraActionDef[] = [
  {
    key: 'perm',
    label: '页面/按钮权限',
    type: 'warning',
    perm: 'sys:role:perm',
    handler: async (row) => {
      currentRole.value = row
      const res: any = await request.get(`/sys/roles/${row.id}`)
      const checkedIds: number[] = res.data?.menuIds || []
      permVisible.value = true
      await nextTick()
      // 仅设置叶子节点避免父节点全选联动误勾
      const leafIds = collectLeafIds(menuTree.value).filter((id) => checkedIds.includes(id))
      treeRef.value?.setCheckedKeys(leafIds, false)
    }
  }
]

function collectLeafIds(nodes: any[]): number[] {
  const out: number[] = []
  for (const n of nodes) {
    if (!n.children || n.children.length === 0) out.push(n.id)
    else out.push(...collectLeafIds(n.children))
  }
  return out
}

function collectAllIds(nodes: any[]): number[] {
  const out: number[] = []
  for (const n of nodes) {
    out.push(n.id)
    if (n.children) out.push(...collectAllIds(n.children))
  }
  return out
}

function checkAll() {
  treeRef.value?.setCheckedKeys(collectAllIds(menuTree.value))
}
function clearAll() {
  treeRef.value?.setCheckedKeys([])
}

async function savePerm() {
  savingPerm.value = true
  try {
    const checked = treeRef.value.getCheckedKeys() || []
    const half = treeRef.value.getHalfCheckedKeys() || []
    const menuIds = Array.from(new Set([...checked, ...half]))
    await request.put(`/sys/roles/${currentRole.value.id}/permissions`, { menuIds })
    ElMessage.success('页面与按钮权限保存成功')
    permVisible.value = false
    crudRef.value?.loadData()
  } finally {
    savingPerm.value = false
  }
}

onMounted(async () => {
  const res: any = await request.get('/sys/menus/tree')
  menuTree.value = res.data || []
})
</script>

<style scoped>
.perm-tip-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
  font-size: 12px;
  color: var(--text-secondary);
}
.tree-wrap {
  height: 430px;
  overflow-y: auto;
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 10px 12px;
  background: var(--bg-elevated);
}
.tree-node-row {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
}
.perm-code {
  font-size: 11px;
  color: var(--text-muted);
  background: var(--bg-surface);
  padding: 1px 6px;
  border-radius: 4px;
  border: 1px solid var(--border-color);
}
</style>
