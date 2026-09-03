<template>
  <el-container class="admin">
    <el-aside width="220px" class="admin-aside">
      <div class="admin-logo">
        <el-icon :size="24"><Setting /></el-icon>
        <span>智慧旅游后台管理系统</span>
      </div>
      <el-menu :default-active="activeMenu" router background-color="#001529" text-color="#ffffffb3"
               active-text-color="#ffffff" class="admin-menu">
        <el-menu-item index="/admin/dashboard"><el-icon><DataBoard /></el-icon>数据看板</el-menu-item>
        <el-menu-item index="/admin/users"><el-icon><User /></el-icon>用户管理</el-menu-item>
        <el-menu-item index="/admin/attractions"><el-icon><Place /></el-icon>旅游景点管理</el-menu-item>
        <el-menu-item index="/admin/destinations"><el-icon><MapLocation /></el-icon>目的地管理</el-menu-item>
        <el-menu-item index="/admin/orders"><el-icon><Tickets /></el-icon>门票订单管理</el-menu-item>
        <el-menu-item index="/admin/routes"><el-icon><Guide /></el-icon>旅游路线管理</el-menu-item>
        <el-menu-item index="/admin/news"><el-icon><News /></el-icon>旅游资讯管理</el-menu-item>
        <el-menu-item index="/admin/bookings"><el-icon><OfficeBuilding /></el-icon>酒店预订管理</el-menu-item>
        <el-menu-item index="/admin/hotels"><el-icon><House /></el-icon>酒店信息管理</el-menu-item>
        <el-menu-item index="/admin/restaurants"><el-icon><Food /></el-icon>餐饮信息管理</el-menu-item>
        <el-menu-item index="/admin/reviews"><el-icon><ChatDotRound /></el-icon>评价审核</el-menu-item>
        <el-menu-item index="/admin/agent"><el-icon><Cpu /></el-icon>Agent 配置</el-menu-item>
        <el-menu-item index="/admin/system"><el-icon><Tools /></el-icon>系统配置</el-menu-item>
        <el-menu-item index="/admin/logs"><el-icon><Document /></el-icon>操作日志</el-menu-item>
        <el-menu-item index="/admin/profile"><el-icon><Postcard /></el-icon>我的信息</el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="admin-header">
        <div class="breadcrumb">
          <el-icon><Location /></el-icon>
          <span>{{ currentTitle }}</span>
        </div>
        <el-dropdown>
          <span class="admin-user">
            <el-avatar :size="30" style="background:#409eff">A</el-avatar>
            {{ userStore.username }}
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item @click="$router.push('/admin/profile')">我的信息</el-dropdown-item>
              <el-dropdown-item divided @click="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>
      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activeMenu = computed(() => route.path)
const currentTitle = computed(() => route.matched[route.matched.length - 1]?.props?.title || '后台管理')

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
}
.admin-logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #fff;
  font-size: 17px;
  font-weight: 600;
  letter-spacing: 1px;
}
.admin-menu {
  border-right: none;
}
.admin-header {
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.breadcrumb {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 15px;
  color: #303133;
}
.admin-user {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  outline: none;
  font-size: 14px;
}
.admin-main {
  background: #f0f2f5;
  padding: 16px;
}
</style>
