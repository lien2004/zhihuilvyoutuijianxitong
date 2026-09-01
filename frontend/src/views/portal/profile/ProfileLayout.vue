<template>
  <div class="page-container">
    <el-row :gutter="16">
      <!-- 左侧菜单 -->
      <el-col :xs="24" :md="5">
        <el-card shadow="never" class="side-card">
          <div class="me">
            <el-avatar :size="56" style="background:#409eff">{{ userStore.username.charAt(0).toUpperCase() }}</el-avatar>
            <div class="me-name">{{ userStore.username }}</div>
          </div>
          <el-menu :default-active="activeMenu" router class="side-menu">
            <el-menu-item index="/profile/info"><el-icon><User /></el-icon>个人资料</el-menu-item>
            <el-menu-item index="/profile/password"><el-icon><Lock /></el-icon>修改密码</el-menu-item>
            <el-menu-item index="/profile/tickets"><el-icon><Tickets /></el-icon>门票订购</el-menu-item>
            <el-menu-item index="/profile/orders"><el-icon><List /></el-icon>我的订单</el-menu-item>
            <el-menu-item index="/profile/bookings"><el-icon><OfficeBuilding /></el-icon>我的预订</el-menu-item>
            <el-menu-item index="/profile/favorites"><el-icon><Star /></el-icon>我的收藏</el-menu-item>
          </el-menu>
        </el-card>
      </el-col>
      <!-- 右侧内容 -->
      <el-col :xs="24" :md="19">
        <el-card shadow="never">
          <router-view />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const userStore = useUserStore()
const activeMenu = computed(() => route.path)
</script>

<style scoped>
.me {
  text-align: center;
  padding: 12px 0 16px;
}
.me-name {
  margin-top: 10px;
  font-weight: 600;
}
.side-menu {
  border-right: none;
}
</style>
