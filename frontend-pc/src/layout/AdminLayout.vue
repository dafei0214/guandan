<template>
  <div class="admin-shell">
    <!-- 严格二级左侧菜单：第一级不可选中，第二级为功能页面 -->
    <aside class="admin-sidebar" :class="{ collapsed }">
      <div class="brand-area">
        <div class="brand-logo">弈</div>
        <div v-if="!collapsed" class="brand-meta">
          <div class="brand-name">智弈掼蛋</div>
          <div class="brand-sub">竞技运营管理平台</div>
        </div>
      </div>

      <div class="menu-scroll">
        <el-menu
          :default-active="route.path"
          :default-openeds="defaultOpeneds"
          :collapse="collapsed"
          :unique-opened="false"
          router
          class="strict-two-level-menu"
        >
          <el-sub-menu v-for="dir in auth.menus" :key="dir.id" :index="'dir-' + dir.id">
            <template #title>
              <el-icon v-if="dir.icon"><component :is="dir.icon" /></el-icon>
              <span>{{ dir.menuName }}</span>
            </template>
            <el-menu-item
              v-for="item in dir.children || []"
              :key="item.id"
              :index="item.path"
            >
              <el-icon v-if="item.icon"><component :is="item.icon" /></el-icon>
              <span>{{ item.menuName }}</span>
            </el-menu-item>
          </el-sub-menu>
        </el-menu>
      </div>

      <div v-if="!collapsed" class="sidebar-footer">
        <span class="green-dot"></span>
        <span>绿色智力竞技合规运行中</span>
      </div>
    </aside>

    <!-- 右侧主区域：锁定 100vh，绝不产生外层滚动条 -->
    <div class="admin-main">
      <header class="admin-header">
        <div class="header-left">
          <el-button text @click="collapsed = !collapsed" class="collapse-btn">
            <el-icon :size="18"><Fold v-if="!collapsed" /><Expand v-else /></el-icon>
          </el-button>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item>{{ currentGroupName }}</el-breadcrumb-item>
            <el-breadcrumb-item><b>{{ currentPageName }}</b></el-breadcrumb-item>
          </el-breadcrumb>
        </div>

        <div class="header-right">
          <el-tooltip content="打开移动端H5小程序端（Apple风格）" placement="bottom">
            <el-button size="small" plain @click="openH5">
              <el-icon><Iphone /></el-icon>
              <span style="margin-left: 4px">移动端H5</span>
            </el-button>
          </el-tooltip>

          <!-- 浅色 / 深色 / 跟随系统 三态主题切换 -->
          <el-segmented
            v-model="themeMode"
            :options="themeOptions"
            size="small"
            @change="(v: any) => theme.setMode(v)"
          />

          <!-- 右上角用户图标下拉菜单：严格包含“修改密码”和“退出登录”两个菜单项 -->
          <el-dropdown trigger="click" @command="onUserCommand">
            <div class="user-trigger">
              <el-avatar :size="28" class="user-avatar">
                {{ (auth.user?.nickname || '管').slice(0, 1) }}
              </el-avatar>
              <span class="user-name">{{ auth.user?.nickname || '管理员' }}</span>
              <el-icon :size="12"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="pwd">
                  <el-icon><Lock /></el-icon>修改密码
                </el-dropdown-item>
                <el-dropdown-item command="logout" divided>
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="admin-content">
        <router-view />
      </main>
    </div>

    <!-- 修改密码弹窗（点击外部区域不关闭） -->
    <el-dialog
      v-model="pwdDialogVisible"
      title="修改个人登录密码"
      width="520px"
      :close-on-click-modal="false"
      class="wide-dialog"
    >
      <el-form :model="pwdForm" label-width="96px">
        <el-form-item label="原密码" required>
          <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入当前原密码" />
        </el-form-item>
        <el-form-item label="新密码" required>
          <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="请输入至少6位新密码" />
        </el-form-item>
        <el-form-item label="确认新密码" required>
          <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="pwdLoading" @click="submitChangePwd">确认修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const theme = useThemeStore()

const collapsed = ref(false)
const themeMode = ref(theme.mode)
const themeOptions = [
  { label: '浅色', value: 'light' },
  { label: '深色', value: 'dark' },
  { label: '系统', value: 'system' }
]

const defaultOpeneds = computed(() => auth.menus.map((d) => 'dir-' + d.id))

const currentGroupName = computed(() => {
  for (const d of auth.menus) {
    if ((d.children || []).some((c) => c.path === route.path)) return d.menuName
  }
  return '运营总览'
})

const currentPageName = computed(() => {
  for (const d of auth.menus) {
    const found = (d.children || []).find((c) => c.path === route.path)
    if (found) return found.menuName
  }
  return (route.meta?.title as string) || '数据工作台'
})

const pwdDialogVisible = ref(false)
const pwdLoading = ref(false)
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

async function onUserCommand(cmd: string) {
  if (cmd === 'pwd') {
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
    pwdForm.confirmPassword = ''
    pwdDialogVisible.value = true
  } else if (cmd === 'logout') {
    await ElMessageBox.confirm('确定要安全退出当前登录账号吗？', '退出确认', {
      confirmButtonText: '确认退出',
      cancelButtonText: '取消',
      type: 'warning',
      closeOnClickModal: false
    })
    await auth.logout()
    ElMessage.success('已安全退出登录')
    router.replace('/login')
  }
}

async function submitChangePwd() {
  if (!pwdForm.oldPassword || !pwdForm.newPassword) {
    ElMessage.warning('请填写完整的原密码和新密码')
    return
  }
  if (pwdForm.newPassword !== pwdForm.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  pwdLoading.value = true
  try {
    await request.post('/auth/change-password', pwdForm)
    ElMessage.success('密码修改成功，请妥善保管新密码')
    pwdDialogVisible.value = false
  } finally {
    pwdLoading.value = false
  }
}

function openH5() {
  const h5Url = `${location.protocol}//${location.hostname}:5174`
  window.open(h5Url, '_blank')
}
</script>

<style scoped>
.admin-shell {
  width: 100vw;
  height: 100vh;
  display: flex;
  overflow: hidden;
  background: var(--bg-canvas);
}

.admin-sidebar {
  width: 222px;
  height: 100vh;
  background: var(--bg-sidebar);
  border-right: 1px solid var(--border-color);
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  transition: width 0.2s ease;
}
.admin-sidebar.collapsed {
  width: 64px;
}

.brand-area {
  height: 52px;
  padding: 0 14px;
  display: flex;
  align-items: center;
  gap: 10px;
  border-bottom: 1px solid var(--border-color);
  flex-shrink: 0;
}
.brand-logo {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  background: linear-gradient(135deg, #2563eb, #0ea5e9);
  color: #fff;
  font-weight: 800;
  font-size: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.brand-name {
  font-size: 14px;
  font-weight: 700;
  line-height: 1.2;
}
.brand-sub {
  font-size: 11px;
  color: var(--text-muted);
}

.menu-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 6px 6px;
}
.menu-scroll::-webkit-scrollbar {
  width: 4px;
}
.menu-scroll::-webkit-scrollbar-thumb {
  background: var(--border-color);
  border-radius: 4px;
}

.strict-two-level-menu {
  border-right: none !important;
  background: transparent !important;
}
:deep(.el-sub-menu__title) {
  height: 38px !important;
  line-height: 38px !important;
  font-weight: 600;
  font-size: 13px;
  color: var(--text-secondary) !important;
  border-radius: 8px;
}
:deep(.el-menu-item) {
  height: 34px !important;
  line-height: 34px !important;
  font-size: 12.5px;
  border-radius: 7px;
  margin: 2px 0;
}
:deep(.el-menu-item.is-active) {
  background: var(--brand-soft) !important;
  color: var(--brand-primary) !important;
  font-weight: 600;
}

.sidebar-footer {
  height: 34px;
  padding: 0 14px;
  border-top: 1px solid var(--border-color);
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11px;
  color: var(--text-muted);
  flex-shrink: 0;
}
.green-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #10b981;
  box-shadow: 0 0 6px rgba(16, 185, 129, 0.7);
}

.admin-main {
  flex: 1;
  min-width: 0;
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.admin-header {
  height: 52px;
  background: var(--bg-surface);
  border-bottom: 1px solid var(--border-color);
  padding: 0 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;
}
.header-left, .header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.collapse-btn {
  padding: 4px 6px;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 10px 4px 6px;
  border-radius: 999px;
  border: 1px solid var(--border-color);
  background: var(--bg-elevated);
  cursor: pointer;
  transition: border-color 0.15s;
}
.user-trigger:hover {
  border-color: var(--brand-primary);
}
.user-avatar {
  background: linear-gradient(135deg, #2563eb, #10b981);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
}
.user-name {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--text-primary);
}

.admin-content {
  flex: 1;
  min-height: 0;
  padding: 12px 14px;
  overflow: hidden;
}
</style>
