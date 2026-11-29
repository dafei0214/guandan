import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { getStoredToken } from '@/utils/request'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'Login', component: () => import('@/views/LoginView.vue'), meta: { public: true, title: '安全登录' } },
    {
      path: '/',
      component: () => import('@/layout/AdminLayout.vue'),
      redirect: '/dashboard',
      children: [
        { path: 'dashboard', component: () => import('@/views/DashboardView.vue'), meta: { title: '数据工作台' } },
        { path: 'bases', component: () => import('@/views/biz/BaseManageView.vue'), meta: { title: '合作基地管理' } },
        { path: 'base-applies', component: () => import('@/views/biz/BaseApplyView.vue'), meta: { title: '基地入驻审核' } },
        { path: 'matches', component: () => import('@/views/biz/MatchManageView.vue'), meta: { title: '约搭子大厅管理' } },
        { path: 'member-quotas', component: () => import('@/views/biz/MemberQuotaView.vue'), meta: { title: '会员与基地次卡' } },
        { path: 'member-orders', component: () => import('@/views/biz/MemberOrderView.vue'), meta: { title: '会员充值订单' } },
        { path: 'verify-records', component: () => import('@/views/biz/VerifyRecordView.vue'), meta: { title: '基地核销记录' } },
        { path: 'tournaments', component: () => import('@/views/biz/TournamentManageView.vue'), meta: { title: '官方赛事管理' } },
        { path: 'courses', component: () => import('@/views/biz/CourseManageView.vue'), meta: { title: '认证课程管理' } },
        { path: 'rankings', component: () => import('@/views/biz/ScoreRankView.vue'), meta: { title: '积分与段位管理' } },
        { path: 'banners', component: () => import('@/views/biz/BannerManageView.vue'), meta: { title: '首页轮播图管理' } },
        { path: 'coupons', component: () => import('@/views/biz/CouponManageView.vue'), meta: { title: '优惠券管理' } },
        { path: 'invites', component: () => import('@/views/biz/InviteManageView.vue'), meta: { title: '邀请裂变数据' } },
        { path: 'sys/users', component: () => import('@/views/sys/SysUserView.vue'), meta: { title: '用户管理' } },
        { path: 'sys/roles', component: () => import('@/views/sys/SysRoleView.vue'), meta: { title: '角色与权限' } },
        { path: 'sys/dicts', component: () => import('@/views/sys/SysDictView.vue'), meta: { title: '字典管理' } },
        { path: 'sys/configs', component: () => import('@/views/sys/SysConfigView.vue'), meta: { title: '参数配置' } },
        { path: 'sys/logs', component: () => import('@/views/sys/SysLogView.vue'), meta: { title: '日志管理' } },
        { path: 'sys/jobs', component: () => import('@/views/sys/SysJobMonitorView.vue'), meta: { title: '定时任务与监控' } }
      ]
    }
  ]
})

router.beforeEach(async (to, _from, next) => {
  if (to.meta.public) {
    if (getStoredToken()) {
      const auth = useAuthStore()
      if (!auth.loaded) await auth.fetchProfile()
      if (auth.loaded) return next('/dashboard')
    }
    return next()
  }
  const token = getStoredToken()
  if (!token) return next('/login')
  const auth = useAuthStore()
  if (!auth.loaded) {
    const ok = await auth.fetchProfile()
    if (!ok) return next('/login')
  }
  next()
})

export default router
