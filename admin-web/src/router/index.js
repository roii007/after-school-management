import { createRouter, createWebHashHistory } from 'vue-router'
import { getSession } from '@/api'

const routes = [
  { path: '/login', name: 'login', component: () => import('@/views/Login.vue'), meta: { public: true } },
  { path: '/m', name: 'mobile', component: () => import('@/views/Mobile.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('@/layout/AdminLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'dashboard', component: () => import('@/views/Dashboard.vue'), meta: { title: '工作台', group: '总览' } },
      { path: 'students', name: 'students', component: () => import('@/views/Students.vue'), meta: { title: '学生管理', group: '学籍管理' } },
      { path: 'classes', name: 'classes', component: () => import('@/views/Classes.vue'), meta: { title: '班级管理', group: '学籍管理' } },
      { path: 'courses', name: 'courses', component: () => import('@/views/Courses.vue'), meta: { title: '课程管理', group: '教务管理' } },
      { path: 'teachers', name: 'teachers', component: () => import('@/views/Teachers.vue'), meta: { title: '教师管理', group: '教务管理' } },
      { path: 'works', name: 'works', component: () => import('@/views/WorkAudit.vue'), meta: { title: '作品审核', group: '内容管理' } },
      { path: 'comments', name: 'comments', component: () => import('@/views/Comments.vue'), meta: { title: '作品点评', group: '内容管理' } },
      { path: 'points', name: 'points', component: () => import('@/views/Points.vue'), meta: { title: '积分管理', group: '激励管理' } },
      { path: 'rewards', name: 'rewards', component: () => import('@/views/Rewards.vue'), meta: { title: '奖品与兑换', group: '激励管理' } },
      { path: 'stats', name: 'stats', component: () => import('@/views/Stats.vue'), meta: { title: '数据统计', group: '数据统计' } },
      { path: 'system', name: 'system', component: () => import('@/views/System.vue'), meta: { title: '系统管理', group: '系统管理' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

const ADMIN_ROLES = ['admin', 'academic', 'auditor']
const MOBILE_ROLES = ['teacher', 'parent']

router.beforeEach((to) => {
  document.title = (to.meta.title ? to.meta.title + ' · ' : '') + '课后服务教学管理平台'
  if (to.meta.public) return true
  const session = getSession()
  if (!session || !session.roleCode) return { path: '/login' }
  // 管理端只允许管理类角色进入；教师、家长固定使用移动端
  if (ADMIN_ROLES.includes(session.roleCode)) return true
  if (MOBILE_ROLES.includes(session.roleCode)) return { path: '/m' }
  // 未知角色（含旧版本残留会话）一律退出登录态
  return { path: '/login' }
})

export default router
