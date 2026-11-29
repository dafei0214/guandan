<template>
  <CrudPage ref="crud" :config="config">
    <template #dialogs>
      <el-dialog v-model="authVisible" :title="'分配权限 - ' + authRole.roleName" width="760px" :close-on-click-modal="false">
        <div class="auth-bar">
          <el-checkbox v-model="expandAll" @change="toggleExpand">展开/折叠</el-checkbox>
          <el-checkbox v-model="checkAll" @change="toggleAll">全选/全不选</el-checkbox>
          <el-input v-model="filterText" placeholder="搜索菜单或按钮" clearable size="small" style="width:200px;margin-left:auto" />
          <HelpTip content="勾选页面即可访问该页面；勾选页面下的按钮（新增、修改、删除、导出等）控制按钮级权限。超级管理员默认拥有全部权限。" />
        </div>
        <el-scrollbar height="52vh" class="tree-box">
          <el-tree ref="treeRef" :data="menuTree" show-checkbox node-key="id" :props="{ label: 'menuName', children: 'children' }"
                   :default-expand-all="true" :filter-node-method="(v, d) => !v || d.menuName.includes(v)">
            <template #default="{ data }">
              <span class="node">
                <el-tag v-if="data.menuType === 'M'" size="small" type="info">目录</el-tag>
                <el-tag v-else-if="data.menuType === 'C'" size="small">页面</el-tag>
                <el-tag v-else size="small" type="warning">按钮</el-tag>
                {{ data.menuName }}<span class="perm">{{ data.perms }}</span>
              </span>
            </template>
          </el-tree>
        </el-scrollbar>
        <template #footer><el-button @click="authVisible = false">取消</el-button><el-button type="primary" @click="saveAuth">保存权限</el-button></template>
      </el-dialog>
    </template>
  </CrudPage>
</template>
<script setup>
import { nextTick, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import HelpTip from '@/components/HelpTip.vue'
import { get, put } from '@/api/request'
const crud = ref()
const authVisible = ref(false)
const authRole = reactive({ id: null, roleName: '' })
const menuTree = ref([])
const treeRef = ref()
const expandAll = ref(true)
const checkAll = ref(false)
const filterText = ref('')
watch(filterText, v => treeRef.value?.filter(v))
async function openAuth(row) {
  authRole.id = row.id; authRole.roleName = row.roleName
  const [t, r] = await Promise.all([get('/admin/system/menu/tree'), get('/admin/system/role/' + row.id)])
  menuTree.value = t.data
  authVisible.value = true
  await nextTick()
  const ids = r.data.menuIds || []
  // 仅勾选叶子节点，父节点自动半选/全选
  treeRef.value.setCheckedKeys([])
  ids.forEach(id => { const n = treeRef.value.getNode(id); if (n && n.isLeaf) treeRef.value.setChecked(id, true, false) })
}
function toggleExpand(v) { Object.values(treeRef.value.store.nodesMap).forEach(n => (n.expanded = v)) }
function toggleAll(v) { treeRef.value.setCheckedNodes(v ? flat(menuTree.value) : []) }
const flat = l => l.flatMap(x => [x, ...flat(x.children || [])])
async function saveAuth() {
  const ids = [...treeRef.value.getCheckedKeys(), ...treeRef.value.getHalfCheckedKeys()]
  const r = await put('/admin/system/role/menus', { id: authRole.id, menuIds: ids })
  ElMessage.success(r.msg); authVisible.value = false
}
const config = {
  title: '角色', api: '/admin/system/role', perm: 'system:role', importable: true, nameField: 'roleName',
  help: '角色权限包含“页面权限”和“按钮权限”。点击“分配权限”勾选该角色可访问的菜单页面及页面内按钮。',
  search: [{ prop: 'roleName', label: '角色名称' }, { prop: 'roleKey', label: '权限字符' }, { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }, { prop: 'createTime', label: '创建时间', type: 'daterange' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'roleName', label: '角色名称', link: true }, { prop: 'roleKey', label: '权限字符' },
    { prop: 'sort', label: '排序', minWidth: 70 }, { prop: 'status', label: '状态', dict: 'sys_normal_disable' }, { prop: 'remark', label: '备注', minWidth: 200 },
    { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'roleName', label: '角色名称', required: true }, { prop: 'roleKey', label: '权限字符', required: true, help: '唯一标识，如 operator；admin 为超级管理员保留' },
    { prop: 'sort', label: '排序', type: 'number' }, { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' }, { prop: 'remark', label: '备注', type: 'textarea' }
  ],
  defaults: { sort: 0, status: 0 },
  canDelete: r => r.id !== 1,
  actions: [{ label: '分配权限', perm: 'system:role:auth', show: r => r.roleKey !== 'admin', click: openAuth }]
}
</script>
<style scoped>
.auth-bar { display: flex; align-items: center; gap: 16px; margin-bottom: 10px; }
.tree-box { border: 1px solid var(--gd-border); border-radius: 8px; padding: 8px; }
.node { display: inline-flex; align-items: center; gap: 6px; font-size: 13px; }
.perm { color: var(--gd-text-2); font-size: 12px; margin-left: 6px; }
</style>
