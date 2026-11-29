import { createRouter, createWebHistory } from 'vue-router'
import { useH5AuthStore } from '@/stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      component: () => import('@/layout/TabLayout.vue'),
      redirect: '/home',
      children: [
        { path: 'home', component: () => import('@/views/HomeView.vue') },
        { path: 'matches', component: () => import('@/views/MatchLobbyView.vue') },
        { path: 'events', component: () => import('@/views/EventCourseView.vue') },
        { path: 'mine', component: () => import('@/views/MineView.vue') }
      ]
    },
    { path: '/login', component: () => import('@/views/H5LoginView.vue') },
    { path: '/member', component: () => import('@/views/MemberCenterView.vue') },
    { path: '/coupons', component: () => import('@/views/MyCouponsView.vue') },
    { path: '/scores', component: () => import('@/views/MyScoresView.vue') },
    { path: '/base-apply', component: () => import('@/views/BaseApplyFormView.vue') },
    { path: '/invite', component: () => import('@/views/InvitePosterView.vue') }
  ]
})

router.beforeEach(async () => {
  const auth = useH5AuthStore()
  if (!auth.loggedIn) {
    await auth.fetchMe()
  }
})

export default router
