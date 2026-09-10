<template>
  <el-container class="admin">
    <el-aside :width="collapsed ? '64px' : '220px'" class="admin-aside">
      <div class="admin-logo">
        <el-icon :size="26" color="#409eff"><Promotion /></el-icon>
        <span v-show="!collapsed">智慧旅游管理平台</span>
      </div>
      <el-scrollbar class="admin-menu-wrap">
        <el-menu :default-active="activeMenu" router :collapse="collapsed" :collapse-transition="false"
                 background-color="#001529" text-color="#ffffffb3" active-text-color="#ffffff"
                 :default-openeds="groupKeys">
          <el-menu-item index="/admin/dashboard">
            <el-icon><DataBoard /></el-icon>
            <template #title>数据看板</template>
          </el-menu-item>

          <el-sub-menu index="user-group">
            <template #title><el-icon><User /></el-icon><span>用户运营</span></template>
            <el-menu-item index="/admin/users">用户列表</el-menu-item>
            <el-menu-item index="/admin/reviews">评价审核</el-menu-item>
          </el-sub-menu>

          <el-sub-menu index="resource-group">
            <template #title><el-icon><Place /></el-icon><span>旅游资源</span></template>
            <el-menu-item index="/admin/attractions">景点管理</el-menu-item>
            <el-menu-item index="/admin/destinations">目的地管理</el-menu-item>
          </el-sub-menu>

          <el-sub-menu index="hotel-group">
            <template #title><el-icon><OfficeBuilding /></el-icon><span>酒店餐饮</span></template>
            <el-menu-item index="/admin/hotels">酒店管理</el-menu-item>
            <el-menu-item index="/admin/restaurants">餐饮管理</el-menu-item>
          </el-sub-menu>

          <el-sub-menu index="trade-group">
            <template #title><el-icon><Tickets /></el-icon><span>交易管理</span></template>
            <el-menu-item index="/admin/orders">门票订单</el-menu-item>
            <el-menu-item index="/admin/bookings">酒店预订</el-menu-item>
          </el-sub-menu>

          <el-sub-menu index="content-group">
            <template #title><el-icon><Guide /></el-icon><span>内容管理</span></template>
            <el-menu-item index="/admin/routes">旅游路线</el-menu-item>
            <el-menu-item index="/admin/news">旅游资讯</el-menu-item>
          </el-sub-menu>

          <el-sub-menu index="system-group">
            <template #title><el-icon><Tools /></el-icon><span>系统管理</span></template>
            <el-menu-item index="/admin/agent">Agent 配置</el-menu-item>
            <el-menu-item index="/admin/system">系统配置</el-menu-item>
            <el-menu-item index="/admin/logs">操作日志</el-menu-item>
            <el-menu-item index="/admin/profile">我的信息</el-menu-item>
          </el-sub-menu>
        </el-menu>
      </el-scrollbar>
    </el-aside>

    <el-container>
      <el-header class="admin-header">
        <div class="header-left">
          <el-icon class="collapse-btn" :size="18" @click="collapsed = !collapsed">
            <Fold v-if="!collapsed" />
            <Expand v-else />
          </el-icon>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item>{{ breadcrumb[0] }}</el-breadcrumb-item>
            <el-breadcrumb-item v-if="breadcrumb[1]">{{ breadcrumb[1] }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-tooltip content="返回门户首页" placement="bottom">
            <el-icon class="header-action" :size="17" @click="$router.push('/')"><HomeFilled /></el-icon>
          </el-tooltip>
          <el-tooltip content="全屏数据大屏" placement="bottom">
            <el-icon class="header-action" :size="17" @click="$router.push('/screen')"><DataLine /></el-icon>
          </el-tooltip>
          <el-dropdown>
            <span class="admin-user">
              <el-avatar :size="30" style="background:#409eff">{{ avatarText }}</el-avatar>
              <span class="admin-username">{{ userStore.username }}</span>
              <el-icon :size="12"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="$router.push('/admin/profile')">我的信息</el-dropdown-item>
                <el-dropdown-item divided @click="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const collapsed = ref(false)
const activeMenu = computed(() => route.path)

const groupKeys = ['user-group', 'resource-group', 'hotel-group', 'trade-group', 'content-group', 'system-group']

// 路径 -> [分组名, 页面名]（企业级两级面包屑）
const MENU_META = {
  '/admin/dashboard': ['工作台', '数据看板'],
  '/admin/users': ['用户运营', '用户列表'],
  '/admin/reviews': ['用户运营', '评价审核'],
  '/admin/attractions': ['旅游资源', '景点管理'],
  '/admin/destinations': ['旅游资源', '目的地管理'],
  '/admin/hotels': ['酒店餐饮', '酒店管理'],
  '/admin/restaurants': ['酒店餐饮', '餐饮管理'],
  '/admin/orders': ['交易管理', '门票订单'],
  '/admin/bookings': ['交易管理', '酒店预订'],
  '/admin/routes': ['内容管理', '旅游路线'],
  '/admin/news': ['内容管理', '旅游资讯'],
  '/admin/agent': ['系统管理', 'Agent 配置'],
  '/admin/system': ['系统管理', '系统配置'],
  '/admin/logs': ['系统管理', '操作日志'],
  '/admin/profile': ['系统管理', '我的信息'],
}

const breadcrumb = computed(() => MENU_META[route.path] || ['后台管理', ''])

const avatarText = computed(() => (userStore.username || 'A').charAt(0).toUpperCase())

const logout = () => {
  userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.admin {
  min-height: 100vh;
}
.admin-aside {
  background: #001529;
  display: flex;
  flex-direction: column;
  transition: width 0.25s;
  overflow: hidden;
}
.admin-logo {
  height: 60px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  color: #fff;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 1px;
  white-space: nowrap;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
}
.admin-menu-wrap {
  flex: 1;
}
.admin-menu {
  border-right: none;
}
.admin-menu:not(.el-menu--collapse) {
  width: 220px;
}
.admin-menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.06);
}
.admin-menu :deep(.el-sub-menu__title:hover) {
  background: rgba(255, 255, 255, 0.06);
}
.admin-menu :deep(.el-menu-item.is-active) {
  background: #409eff;
  color: #fff;
}
.admin-header {
  height: 56px;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.06);
}
.header-left {
  display: flex;
  align-items: center;
  gap: 14px;
}
.collapse-btn {
  cursor: pointer;
  color: #606266;
  transition: color 0.2s;
}
.collapse-btn:hover {
  color: #409eff;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 18px;
}
.header-action {
  cursor: pointer;
  color: #606266;
  transition: color 0.2s;
}
.header-action:hover {
  color: #409eff;
}
.admin-user {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  outline: none;
  font-size: 14px;
  color: #303133;
}
.admin-username {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.admin-main {
  background: #f0f2f5;
  padding: 16px;
}
</style>
