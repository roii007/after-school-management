<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getSession, logout, getDashboard } from '@/api'

const route = useRoute()
const router = useRouter()
const collapsed = ref(false)
const session = ref(getSession() || {})
const pending = ref(0)

const pageTitle = computed(() => route.meta.title || '工作台')
const groupTitle = computed(() => route.meta.group || '总览')

const menus = [
  { index: '/dashboard', label: '工作台', icon: 'Odometer' },
  {
    label: '学籍管理', icon: 'School', children: [
      { index: '/students', label: '学生管理', icon: 'User' },
      { index: '/classes', label: '班级管理', icon: 'Collection' }
    ]
  },
  {
    label: '教务管理', icon: 'Reading', children: [
      { index: '/courses', label: '课程管理', icon: 'Notebook' },
      { index: '/teachers', label: '教师管理', icon: 'Avatar' }
    ]
  },
  {
    label: '内容管理', icon: 'Picture', children: [
      { index: '/works', label: '作品审核', icon: 'Finished' },
      { index: '/comments', label: '作品点评', icon: 'ChatDotRound' }
    ]
  },
  {
    label: '激励管理', icon: 'Medal', children: [
      { index: '/points', label: '积分管理', icon: 'Coin' },
      { index: '/rewards', label: '奖品与兑换', icon: 'Present' }
    ]
  },
  { index: '/stats', label: '数据统计', icon: 'TrendCharts' },
  { index: '/system', label: '系统管理', icon: 'Setting' }
]

getDashboard().then((d) => {
  pending.value = d.pendingCount
}).catch(() => {
  pending.value = 0
})

function onCommand(cmd) {
  if (cmd === 'logout') {
    logout().then(() => router.replace('/login'))
  } else if (cmd === 'mobile') {
    router.push('/m')
  } else if (cmd === 'reset') {
    import('@/api').then(async ({ resetDemoData }) => {
      try {
        await resetDemoData()
        ElMessage.success('演示数据已重置')
        setTimeout(() => location.reload(), 400)
      } catch (e) {
        ElMessage.warning(e.message || '当前为真实接口模式，重置演示数据仅 Mock 模式可用')
      }
    })
  }
}

const roleTag = computed(() => {
  const map = { admin: '管理员', academic: '教务', teacher: '教师', auditor: '审核员', parent: '家长' }
  return map[session.value.roleCode] || '访客'
})
</script>

<template>
  <el-container class="shell">
    <el-aside class="aside" :width="collapsed ? '76px' : '238px'">
      <div class="logo">
        <div class="logo-mark">课</div>
        <div v-if="!collapsed" class="logo-text">
          <strong>课后服务</strong>
          <span>教学管理平台</span>
        </div>
      </div>
      <el-scrollbar class="menu-scroll">
        <el-menu
          :default-active="route.path"
          :collapse="collapsed"
          :collapse-transition="false"
          router
          class="menu"
          background-color="transparent"
          text-color="#a9b8d4"
          active-text-color="#ffffff"
        >
          <template v-for="item in menus" :key="item.label || item.index">
            <el-sub-menu v-if="item.children" :index="item.label">
              <template #title>
                <el-icon><component :is="item.icon" /></el-icon>
                <span>{{ item.label }}</span>
              </template>
              <el-menu-item v-for="c in item.children" :key="c.index" :index="c.index">
                <el-icon><component :is="c.icon" /></el-icon>
                <span>{{ c.label }}</span>
              </el-menu-item>
            </el-sub-menu>
            <el-menu-item v-else :index="item.index">
              <el-icon><component :is="item.icon" /></el-icon>
              <template #title>{{ item.label }}</template>
            </el-menu-item>
          </template>
        </el-menu>
      </el-scrollbar>
      <div v-if="!collapsed" class="aside-foot">
        <div class="term">{{ session.schoolId === 2 ? '实验初级中学' : '阳光第一小学' }}</div>
        <div class="term-sub">2024-2025 学年第一学期</div>
      </div>
    </el-aside>

    <el-container class="main">
      <el-header class="header">
        <div class="header-left">
          <el-button text class="collapse-btn" @click="collapsed = !collapsed">
            <el-icon :size="18"><Fold v-if="!collapsed" /><Expand v-else /></el-icon>
          </el-button>
          <div class="crumb">
            <span class="crumb-group">{{ groupTitle }}</span>
            <el-icon class="crumb-sep"><ArrowRight /></el-icon>
            <span class="crumb-current">{{ pageTitle }}</span>
          </div>
        </div>
        <div class="header-right">
          <el-tooltip content="移动端（教师 / 家长）" placement="bottom">
            <el-button class="mobile-btn" text @click="router.push('/m')">
              <el-icon :size="17"><Iphone /></el-icon>
              <span>移动端</span>
            </el-button>
          </el-tooltip>
          <el-badge :value="pending" :hidden="!pending" class="bell">
            <el-button text circle @click="router.push('/works')">
              <el-icon :size="18"><Bell /></el-icon>
            </el-button>
          </el-badge>
          <el-divider direction="vertical" />
          <el-dropdown trigger="click" @command="onCommand">
            <div class="user">
              <div class="avatar">{{ (session.name || 'A').slice(0, 1) }}</div>
              <div class="user-meta">
                <strong>{{ session.name || '管理员' }}</strong>
                <span>{{ roleTag }}</span>
              </div>
              <el-icon><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="mobile">切换到移动端</el-dropdown-item>
                <el-dropdown-item command="reset">重置演示数据</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      <el-main class="content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.shell {
  height: 100vh;
  background: var(--page-bg);
}

.aside {
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, #0d1c36 0%, #0a1528 100%);
  transition: width 0.2s ease;
  overflow: hidden;
}

.logo {
  height: 68px;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 20px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.07);
  flex-shrink: 0;
}

.logo-mark {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  background: linear-gradient(135deg, #4f8bff, #2f62f0);
  color: #fff;
  font-weight: 700;
  font-size: 18px;
  display: grid;
  place-items: center;
  box-shadow: 0 6px 16px rgba(47, 98, 240, 0.4);
  flex-shrink: 0;
}

.logo-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
  color: #fff;
  white-space: nowrap;
}

.logo-text strong {
  font-size: 16px;
  letter-spacing: 1px;
}

.logo-text span {
  font-size: 11px;
  color: #7c90b4;
  letter-spacing: 0.5px;
}

.menu-scroll {
  flex: 1;
}

.menu {
  border-right: none;
  padding: 10px 10px 20px;
}

.menu :deep(.el-menu-item),
.menu :deep(.el-sub-menu__title) {
  height: 44px;
  line-height: 44px;
  border-radius: 9px;
  margin: 2px 0;
  font-size: 13.5px;
}

.menu :deep(.el-menu-item:hover),
.menu :deep(.el-sub-menu__title:hover) {
  background: rgba(255, 255, 255, 0.06) !important;
}

.menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, #2f62f0, #3f7bff) !important;
  box-shadow: 0 6px 16px rgba(47, 98, 240, 0.35);
}

.menu :deep(.el-sub-menu .el-menu-item) {
  min-width: 0;
  padding-left: 46px !important;
}

.aside-foot {
  padding: 14px 20px 18px;
  border-top: 1px solid rgba(255, 255, 255, 0.07);
  color: #7c90b4;
  font-size: 12px;
  line-height: 1.7;
  white-space: nowrap;
}

.aside-foot .term {
  color: #cfdcf3;
}

.header {
  height: 64px;
  background: #fff;
  border-bottom: 1px solid var(--line);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 22px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 6px;
}

.collapse-btn {
  color: #64748b;
}

.crumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13.5px;
}

.crumb-group {
  color: var(--text-sub);
}

.crumb-sep {
  color: #c2cbd9;
  font-size: 12px;
}

.crumb-current {
  font-weight: 600;
  color: var(--text-main);
}

.header-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.mobile-btn {
  color: #475569;
  gap: 5px;
}

.bell :deep(.el-badge__content) {
  top: 8px;
  right: 12px;
}

.user {
  display: flex;
  align-items: center;
  gap: 9px;
  cursor: pointer;
  padding: 4px 6px;
  border-radius: 10px;
}

.user:hover {
  background: #f4f7fd;
}

.avatar {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: linear-gradient(135deg, #e8efff, #cfdcff);
  color: #2f62f0;
  font-weight: 700;
  display: grid;
  place-items: center;
}

.user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.user-meta strong {
  font-size: 13px;
}

.user-meta span {
  font-size: 11px;
  color: var(--text-sub);
}

.content {
  padding: 0;
  overflow-y: auto;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.16s ease, transform 0.16s ease;
}

.fade-enter-from {
  opacity: 0;
  transform: translateY(6px);
}

.fade-leave-to {
  opacity: 0;
}

@media (max-width: 900px) {
  .aside {
    width: 76px !important;
  }
  .logo-text,
  .aside-foot {
    display: none;
  }
  .crumb-group,
  .crumb-sep {
    display: none;
  }
}
</style>
