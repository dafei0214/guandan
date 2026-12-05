<template>
  <div class="layout" :class="{ collapsed: app.collapse }">
    <aside class="sider">
      <div class="logo" @click="$router.push('/')">
        <img src="/logo.png" class="logo-img" alt="山城约掼" />
        <div v-show="!app.collapse" class="logo-title">
          <span class="logo-text">山城约掼</span>
          <span class="logo-sub">运营管理台</span>
        </div>
      </div>
      <el-scrollbar class="menu-scroll">
        <el-menu :default-active="$route.path" :collapse="app.collapse" :collapse-transition="false" router unique-opened
                 :default-openeds="openeds" class="side-menu">
          <el-sub-menu v-for="dir in user.menus" :key="dir.id" :index="dir.path">
            <template #title>
              <el-icon><component :is="dir.icon || 'Menu'" /></el-icon>
              <span>{{ dir.menuName }}</span>
            </template>
            <el-menu-item v-for="m in dir.children" :key="m.id" :index="joinPath(dir.path, m.path)">
              <el-icon><component :is="m.icon || 'Document'" /></el-icon>
              <template #title>{{ m.menuName }}</template>
            </el-menu-item>
          </el-sub-menu>
        </el-menu>
      </el-scrollbar>
    </aside>
    <section class="main">
      <header class="header">
        <el-icon class="hbtn" @click="app.toggleCollapse()"><Fold v-if="!app.collapse" /><Expand v-else /></el-icon>
        <el-breadcrumb separator="/">
          <el-breadcrumb-item>{{ $route.meta.parent || '首页' }}</el-breadcrumb-item>
          <el-breadcrumb-item>{{ $route.meta.title }}</el-breadcrumb-item>
        </el-breadcrumb>
        <div class="spacer" />
        <el-tooltip content="打开会员端 H5（新窗口）" placement="bottom">
          <a class="hbtn h5link" href="/h5/" target="_blank"><el-icon><Iphone /></el-icon><span>移动端H5</span></a>
        </el-tooltip>
        <el-tooltip content="刷新当前页" placement="bottom">
          <el-icon class="hbtn" @click="reloadView"><Refresh /></el-icon>
        </el-tooltip>
        <el-tooltip content="全屏" placement="bottom">
          <el-icon class="hbtn" @click="toggleFull"><FullScreen /></el-icon>
        </el-tooltip>
        <el-dropdown trigger="click" @command="app.setTheme">
          <span class="hbtn theme-btn" :title="'主题：' + themeLabel">
            <el-icon><Moon v-if="app.isDark" /><Sunny v-else /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="light" :class="{ on: app.theme === 'light' }"><el-icon><Sunny /></el-icon>浅色模式</el-dropdown-item>
              <el-dropdown-item command="dark" :class="{ on: app.theme === 'dark' }"><el-icon><Moon /></el-icon>深色模式</el-dropdown-item>
              <el-dropdown-item command="auto" :class="{ on: app.theme === 'auto' }"><el-icon><Monitor /></el-icon>跟随系统</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-dropdown trigger="click" @command="onUserCmd">
          <div class="user-box">
            <el-avatar :size="30" :src="user.user?.avatar" class="avatar">{{ (user.user?.nickname || 'A').slice(0, 1) }}</el-avatar>
            <span class="uname">{{ user.user?.nickname }}</span>
            <el-icon><ArrowDown /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="pwd"><el-icon><Lock /></el-icon>修改密码</el-dropdown-item>
              <el-dropdown-item command="logout" divided><el-icon><SwitchButton /></el-icon>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </header>
      <main class="content">
        <router-view v-slot="{ Component }">
          <component :is="Component" v-if="alive" :key="$route.fullPath" />
        </router-view>
      </main>
    </section>
    <PasswordDialog v-model="pwdVisible" />
  </div>
</template>

<script setup>
import { computed, nextTick, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useAppStore } from '@/store/app'
import { useUserStore } from '@/store/user'
import PasswordDialog from '@/components/PasswordDialog.vue'

const app = useAppStore()
const user = useUserStore()
const router = useRouter()
const pwdVisible = ref(false)
const alive = ref(true)
const openeds = computed(() => user.menus.slice(0, 1).map(d => d.path))
const themeLabel = computed(() => ({ light: '浅色', dark: '深色', auto: '跟随系统' }[app.theme]))
const joinPath = (a, b) => `${a}/${b}`.replace(/\/+/g, '/')

function reloadView() { alive.value = false; nextTick(() => (alive.value = true)) }
function toggleFull() { document.fullscreenElement ? document.exitFullscreen() : document.documentElement.requestFullscreen() }
function onUserCmd(cmd) {
  if (cmd === 'pwd') pwdVisible.value = true
  if (cmd === 'logout') {
    ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning', closeOnClickModal: false }).then(async () => {
      await user.logout()
      router.replace('/login')
    }).catch(() => {})
  }
}
</script>

<style scoped>
.layout { display: flex; height: 100vh; }
.sider { width: 216px; background: var(--gd-sider); border-right: 1px solid var(--gd-border); display: flex; flex-direction: column; transition: width .2s; }
.collapsed .sider { width: 64px; }
.logo { height: 56px; display: flex; align-items: center; gap: 10px; padding: 0 16px; cursor: pointer; border-bottom: 1px solid var(--gd-border); }
.logo-img { width: 34px; height: 34px; border-radius: 9px; object-fit: cover; flex-shrink: 0; box-shadow: 0 2px 8px rgba(200, 16, 46, .24); }
.logo-title { display: flex; flex-direction: column; line-height: 1.15; min-width: 0; }
.logo-text { font-weight: 700; font-size: 16px; letter-spacing: .5px; white-space: nowrap; }
.logo-sub { font-size: 10px; color: var(--gd-text-2); letter-spacing: .8px; white-space: nowrap; margin-top: 1px; }
.menu-scroll { flex: 1; }
.side-menu { border-right: none; background: transparent; --el-menu-bg-color: transparent; --el-menu-item-height: 44px; --el-menu-sub-item-height: 42px; }
.side-menu :deep(.el-menu-item.is-active) { background: var(--el-color-primary-light-9); border-radius: 8px; font-weight: 600; }
.side-menu :deep(.el-menu-item) { margin: 2px 8px; border-radius: 8px; }
.side-menu :deep(.el-sub-menu__title) { color: var(--gd-text-2); font-size: 13px; }
.main { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.header { height: 56px; display: flex; align-items: center; gap: 14px; padding: 0 18px; background: var(--gd-card); border-bottom: 1px solid var(--gd-border); flex-shrink: 0; }
.spacer { flex: 1; }
.hbtn { font-size: 18px; cursor: pointer; color: var(--el-text-color-regular); display: inline-flex; align-items: center; }
.hbtn:hover { color: var(--el-color-primary); }
.user-box { display: flex; align-items: center; gap: 8px; cursor: pointer; outline: none; }
.avatar { background: var(--el-color-primary); color: #fff; }
.uname { font-size: 14px; }
.content { flex: 1; min-height: 0; padding: 12px; overflow: hidden; }
:deep(.on) { color: var(--el-color-primary); font-weight: 600; }
.h5link { display: inline-flex; align-items: center; gap: 4px; font-size: 13px; color: inherit; text-decoration: none; width: auto !important; padding: 0 8px; }
</style>
