import { createRouter, createWebHashHistory } from 'vue-router'
import { getToken } from '@/utils/auth'

const modules = import.meta.glob('../views/**/*.vue')
const v = p => modules[`../views/${p}.vue`]
const routes = [
  { path: '/', redirect: '/home' },
  { path: '/login', component: v('login/index'), meta: { title: '登录' } },
  { path: '/home', component: v('home/index'), meta: { title: '掼蛋', keepKey: 'home' } },
  { path: '/match', component: v('match/index'), meta: { title: '约搭子', keepKey: 'match' } },
  { path: '/event', component: v('event/index'), meta: { title: '赛事', keepKey: 'event' } },
  { path: '/mine', component: v('mine/index'), meta: { title: '我的', keepKey: 'mine' } },
  { path: '/match/create', component: v('match/create'), meta: { title: '发起约局', auth: true } },
  { path: '/match/my', component: v('match/my'), meta: { title: '我的约局', auth: true } },
  { path: '/match/:id', component: v('match/detail'), meta: { title: '约局详情' } },
  { path: '/screen/:id', component: v('event/screen'), meta: { title: '赛事投屏大屏' } },
  { path: '/event/table/:id', component: v('event/table'), meta: { title: '现场录分' } },
  { path: '/event/:id/cert/:awardId', component: v('event/cert'), meta: { title: '电子荣誉证书' } },
  { path: '/event/:id/live', component: v('event/live'), meta: { title: '实时榜单' } },
  { path: '/event/:id', component: v('event/detail'), meta: { title: '赛事详情' } },
  { path: '/course/:id', component: v('event/course'), meta: { title: '课程详情' } },
  { path: '/instructors', component: v('instructor/index'), meta: { title: '认证讲师与裁判' } },
  { path: '/instructor/:id', component: v('instructor/detail'), meta: { title: '导师档案' } },
  { path: '/orgs', component: v('org/index'), meta: { title: '俱乐部与门店' } },
  { path: '/org/:id', component: v('org/detail'), meta: { title: '组织主页' } },
  { path: '/nearby', component: v('base/nearby'), meta: { title: '附近发现' } },
  { path: '/ranking', component: v('event/ranking'), meta: { title: '排行榜' } },
  { path: '/bases', component: v('base/list'), meta: { title: '合作基地' } },
  { path: '/base/:id/book', component: v('base/book'), meta: { title: '预约牌桌' } },
  { path: '/base/:id', component: v('base/detail'), meta: { title: '基地详情' } },
  { path: '/mine/member', component: v('mine/member'), meta: { title: '会员中心', auth: true } },
  { path: '/mine/orders', component: v('mine/orders'), meta: { title: '开卡记录', auth: true } },
  { path: '/mine/coupons', component: v('mine/coupons'), meta: { title: '我的优惠券', auth: true } },
  { path: '/mine/points', component: v('mine/points'), meta: { title: '我的段位积分', auth: true } },
  { path: '/mine/invite', component: v('mine/invite'), meta: { title: '邀请好友', auth: true } },
  { path: '/mine/apply', component: v('mine/apply'), meta: { title: '基地入驻', auth: true } },
  { path: '/mine/org-apply', component: v('mine/orgApply'), meta: { title: '俱乐部入驻', auth: true } },
  { path: '/mine/merchant-orders', component: v('mine/merchantOrders'), meta: { title: '我的订单与核销', auth: true } },
  { path: '/mine/growth', component: v('mine/growth'), meta: { title: '成长档案与战报', auth: true } },
  { path: '/mine/messages', component: v('mine/messages'), meta: { title: '消息', auth: true } },
  { path: '/mine/code', component: v('mine/code'), meta: { title: '核销码', auth: true } },
  { path: '/mine/owner', component: v('mine/owner'), meta: { title: '基地核销', auth: true } },
  { path: '/mine/events', component: v('mine/events'), meta: { title: '我的赛事课程', auth: true } },
  { path: '/mine/credit', component: v('mine/credit'), meta: { title: '我的信用分', auth: true } },
  { path: '/mine/friends', component: v('mine/friends'), meta: { title: '我的牌友', auth: true } },
  { path: '/member/:id', component: v('member/profile'), meta: { title: '牌友主页' } },
  { path: '/mine/bookings', component: v('mine/bookings'), meta: { title: '我的牌桌预约', auth: true } },
  { path: '/mine/tasks', component: v('mine/tasks'), meta: { title: '签到与掼豆', auth: true } },
  { path: '/activity', component: v('activity/index'), meta: { title: '活动专区' } },
  { path: '/activity/likes', component: v('activity/likes'), meta: { title: '集赞领券' } },
  { path: '/activity/my', component: v('activity/my'), meta: { title: '我的拼团与集赞', auth: true } },
  { path: '/activity/:id', component: v('activity/detail'), meta: { title: '活动详情' } },
  { path: '/group/:teamId', component: v('activity/team'), meta: { title: '拼团详情' } },
  { path: '/school', component: v('school/index'), meta: { title: '掼蛋学堂' } },
  { path: '/school/:id', component: v('school/detail'), meta: { title: '掼蛋学堂' } },
  { path: '/mine/wallet', component: v('mine/wallet'), meta: { title: '我的钱包', auth: true } },
  { path: '/mine/goods-orders', component: v('mine/goodsOrders'), meta: { title: '商品订单', auth: true } },
  { path: '/mine/merchant', component: v('mine/merchant'), meta: { title: '商家工作台', auth: true } },
  { path: '/mall', component: v('mall/index'), meta: { title: '周边商家' } },
  { path: '/goods/:id', component: v('mall/goods'), meta: { title: '商品详情' } },
  { path: '/like/:taskId', component: v('activity/like'), meta: { title: '集赞' } },
  { path: '/score', component: v('score/index'), meta: { title: '记分本', auth: true } },
  { path: '/score/:id', component: v('score/board'), meta: { title: '记分', auth: true } },
  { path: '/mine/settings', component: v('mine/settings'), meta: { title: '设置', auth: true } },
  { path: '/:p(.*)*', redirect: '/home' }
]
const router = createRouter({ history: createWebHashHistory(), routes, scrollBehavior: (to, from, saved) => saved || { top: 0 } })
router.beforeEach(to => {
  document.title = to.meta.title || '掼蛋'
  if (to.meta.auth && !getToken()) return { path: '/login', query: { redirect: to.fullPath } }
})
export default router
