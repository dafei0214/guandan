import { createRouter, createWebHashHistory } from 'vue-router'
import { getToken } from '@/utils/auth'
import { useUserStore } from '@/store/user'
import Layout from '@/layout/Layout.vue'

const views = import.meta.glob('../views/**/index.vue')

const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/login', component: () => import('@/views/login/index.vue'), meta: { title: '登录' } },
    { path: '/', name: 'Root', component: Layout, redirect: '/home/dashboard', children: [] },
    { path: '/:pathMatch(.*)*', component: () => import('@/views/error/404.vue') }
  ]
})

/** 根据后端菜单（二级）动态注册路由 */
function addDynamic(menus) {
  for (const dir of menus) {
    for (const m of dir.children || []) {
      const loader = views[`../views/${m.component}.vue`]
      if (!loader) continue
      const path = `${dir.path}/${m.path}`.replace(/\/+/g, '/')
      router.addRoute('Root', { path, component: loader, meta: { title: m.menuName, parent: dir.menuName, icon: m.icon } })
    }
  }
}

router.beforeEach(async to => {
  document.title = (to.meta.title ? to.meta.title + ' - ' : '') + '掼蛋小程序管理平台'
  if (to.path === '/login') return true
  if (!getToken()) return { path: '/login', query: { redirect: to.fullPath } }
  const store = useUserStore()
  if (!store.loaded) {
    try {
      await store.load()
      addDynamic(store.menus)
      return { ...to, replace: true }
    } catch {
      return { path: '/login' }
    }
  }
  if (to.path === '/home/dashboard' && !router.hasRoute && !to.matched.length) return true
  return true
})

export default router
