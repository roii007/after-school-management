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

router.beforeEach((to) => {
  document.title = (to.meta.title ? to.meta.title + ' · ' : '') + '课后服务教学管理平台'
  if (to.meta.public) return true
  const session = getSession()
  if (!session) return { path: '/login' }
  // 教师与家长只能使用移动端，禁止进入管理端页面
  if (['teacher', 'parent'].includes(session.roleCode)) {
    return { path: '/m' }
  }
  return true
})

export default router
